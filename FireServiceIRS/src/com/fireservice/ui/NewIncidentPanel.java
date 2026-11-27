package com.fireservice.ui;

import com.fireservice.model.GhanaRegion;
import com.fireservice.model.Incident;
import com.fireservice.model.IncidentType;
import com.fireservice.model.Severity;
import com.fireservice.model.Station;
import com.fireservice.service.GhanaStations;
import com.fireservice.model.Unit;
import com.fireservice.service.Exporter;
import com.fireservice.service.PhotoStore;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.fireservice.ui.Theme.*;

/**
 * Call-taking wizard used by dispatchers when an emergency call comes in:
 * Location (with map pin) → Emergency → Details (photos and units) → Review → Confirmation.
 */
class NewIncidentPanel extends JPanel implements Page {
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9 ()-]{7,20}$");
    private static final Pattern COORDS = Pattern.compile("^\\s*(-?\\d{1,2}(?:\\.\\d+)?)\\s*[,;\\s]\\s*(-?\\d{1,3}(?:\\.\\d+)?)\\s*$");
    private static final String[] STEP_NAMES = {"Location", "Emergency", "Details", "Review"};
    private static final int LOCATION = 0, EMERGENCY = 1, DETAILS = 2, REVIEW = 3;

    private final Portal app;

    // ---- inputs
    private final JTextField callerName = UI.textField(80);
    private final JTextField callerPhone = UI.textField(25);
    private final JTextField address = UI.textField(150);
    private final JTextField area = UI.textField(60);
    private final JTextField landmark = UI.textField(100);
    private final JTextField coordField = UI.textField(40);
    private final JCheckBox trapped = new JCheckBox("People are trapped or injured");
    private final JTextArea description = UI.textArea(5, 2000);
    private final MapPicker map = new MapPicker();

    // ---- region and responding fire station
    private static final String NO_REGION = "Choose region...";
    private static final String NO_STATION = "Choose station...";
    private final JComboBox<Object> regionBox = UI.combo(regionItems());
    private final JComboBox<Object> stationBox = UI.combo(new Object[]{NO_STATION});
    private final JLabel routeHint = UI.label(" ", 12, MUTED);
    private boolean syncingRoute;

    private final List<Chip> typeChips = new ArrayList<>();
    private final List<Chip> severityChips = new ArrayList<>();
    private IncidentType selectedType = IncidentType.STRUCTURE_FIRE;
    private Severity selectedSeverity = Severity.HIGH;
    private boolean severityChosenByUser;
    private final JLabel severityHint = UI.label(" ", 12, MUTED);

    // ---- photos
    private final List<File> photoFiles = new ArrayList<>();
    private final Map<File, BufferedImage> thumbs = new LinkedHashMap<>();
    private final JPanel photoGrid = UI.transparent(new GridLayout(0, 3, 10, 10));
    private final JLabel photoCount = UI.label(" ", 12, MUTED);

    // ---- units
    private final JPanel unitChecks = UI.transparent(null);
    private final Map<String, JCheckBox> unitBoxes = new LinkedHashMap<>();
    private final JLabel unitHint = UI.label(" ", 12, MUTED);

    // ---- live validation
    private final JLabel errAddress = errorLabel();
    private final JLabel errCoords = errorLabel();
    private final JLabel errPhone = errorLabel();
    private final JLabel errDescription = errorLabel();
    private final JLabel errUnits = errorLabel();
    private final Set<JComponent> touched = new HashSet<>();
    private final boolean[] attempted = new boolean[4];
    private boolean syncingCoords;

    // ---- wizard chrome
    private final CardLayout rootCards = new CardLayout();
    private final JPanel root = new JPanel(rootCards);
    private final CardLayout stepCards = new CardLayout();
    private final JPanel stepHost = new JPanel(stepCards);
    private final Stepper stepper = new Stepper();
    private final JPanel reviewBody = UI.transparent(null);
    private final JLabel navStatus = UI.label(" ", 13, MUTED);
    private RoundButton back, next, logOnly, logDispatch;
    private int step = LOCATION;
    private boolean showingDone;

    // ---- confirmation
    private final JLabel doneId = UI.bold("", 40, ACCENT);
    private final JLabel doneLine = UI.label("", 15, MUTED);
    private final JLabel doneAlert = UI.bold("", 14, DANGER);
    private Incident lastLogged;

    NewIncidentPanel(Portal app) {
        super(new BorderLayout());
        this.app = app;
        setBackground(BG);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        trapped.setOpaque(false);
        trapped.setForeground(WHITE);
        trapped.setFont(font(Font.BOLD, 14));
        trapped.setFocusPainted(false);
        trapped.addActionListener(e -> {
            if (trapped.isSelected() && selectedSeverity.compareTo(Severity.HIGH) < 0) {
                chooseSeverity(Severity.HIGH, false);
                severityHint.setText("Raised to High because people are trapped or injured.");
            }
            suggestUnits();
        });
        callerPhone.setToolTipText("So the crew can call back for directions");
        address.setToolTipText("Street and house number, building name or road");
        coordField.setToolTipText("Latitude, longitude. Filled in when you click the map, or paste coordinates here.");

        watch(address, errAddress);
        watch(callerPhone, errPhone);
        watch(coordField, errCoords);
        watchArea(description, errDescription);
        map.addPinListener(this::pinMoved);
        regionBox.addActionListener(e -> { if (!syncingRoute) regionChosen(); });
        stationBox.addActionListener(e -> { if (!syncingRoute) stationChosen(); });
        fillStations(null);
        coordField.getDocument().addDocumentListener(new SimpleDoc(this::coordsTyped));

        stepHost.setOpaque(false);
        stepHost.add(buildLocationStep(), String.valueOf(LOCATION));
        stepHost.add(buildEmergencyStep(), String.valueOf(EMERGENCY));
        stepHost.add(buildDetailsStep(), String.valueOf(DETAILS));
        stepHost.add(buildReviewStep(), String.valueOf(REVIEW));

        root.setOpaque(false);
        root.add(buildWizard(), "form");
        root.add(buildDone(), "done");
        add(root, BorderLayout.CENTER);

        chooseType(IncidentType.STRUCTURE_FIRE, false);
        showStep(LOCATION);
    }

    // ================================================================ wizard shell

    private JPanel buildWizard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 18), 24, PANEL, EDGE_SOFT, 20);
        card.add(stepper, BorderLayout.NORTH);
        card.add(stepHost, BorderLayout.CENTER);

        RoundButton clear = UI.subtle("Clear form");
        clear.addActionListener(e -> clear());
        back = UI.subtle("Back");
        back.addActionListener(e -> showStep(step - 1));
        next = UI.withIcon(UI.primary("Next"), Icons.Kind.CHECK);
        next.addActionListener(e -> goNext());
        logOnly = UI.subtle("Log without dispatching");
        logOnly.addActionListener(e -> submit(false));
        logDispatch = UI.withIcon(UI.primary("Log & Dispatch"), Icons.Kind.TRUCK).large();
        logDispatch.addActionListener(e -> submit(true));

        JPanel bar = UI.transparent(new BorderLayout(12, 0));
        JPanel left = UI.transparent(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.add(clear);
        left.add(navStatus);
        JPanel right = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.add(back);
        right.add(next);
        right.add(logOnly);
        right.add(logDispatch);
        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        card.add(bar, BorderLayout.SOUTH);
        return card;
    }

    private void showStep(int target) {
        step = Math.max(LOCATION, Math.min(REVIEW, target));
        if (step == REVIEW) renderReview();
        stepCards.show(stepHost, String.valueOf(step));
        stepper.setStep(step);
        back.setVisible(step > LOCATION);
        next.setVisible(step < REVIEW);
        logOnly.setVisible(step == REVIEW);
        logDispatch.setVisible(step == REVIEW);
        refreshErrors();
        SwingUtilities.invokeLater(() -> {
            switch (step) {
                case LOCATION: address.requestFocusInWindow(); break;
                case EMERGENCY: callerPhone.requestFocusInWindow(); break;
                case DETAILS: description.requestFocusInWindow(); break;
                default: logDispatch.requestFocusInWindow();
            }
        });
    }

    private void goNext() {
        attempted[step] = true;
        refreshErrors();
        if (!problems(step).isEmpty()) return;
        showStep(step + 1);
    }

    // ================================================================ step 1: location

    private JPanel buildLocationStep() {
        JPanel p = UI.transparent(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.anchor = GridBagConstraints.NORTHWEST;

        JPanel left = UI.transparent(new GridBagLayout());
        GridBagConstraints l = new GridBagConstraints();
        l.fill = GridBagConstraints.HORIZONTAL;
        l.anchor = GridBagConstraints.NORTHWEST;
        l.weightx = 1;
        int y = 0;
        put(left, l, section(Icons.Kind.PIN, "Where is the emergency?"), 0, y++, 2, 12, 0);
        put(left, l, UI.field("Address *", address), 0, y++, 2, 2, 0);
        put(left, l, errAddress, 0, y++, 2, 10, 0);
        put(left, l, UI.field("Area / district", area), 0, y, 1, 12, 12);
        put(left, l, UI.field("Nearest landmark", landmark), 1, y++, 1, 12, 0);

        put(left, l, UI.field("Map coordinates (latitude, longitude)", coordField), 0, y++, 2, 2, 0);
        put(left, l, errCoords, 0, y++, 2, 8, 0);

        RoundButton clearPin = UI.subtle("Remove pin");
        clearPin.addActionListener(e -> {
            map.clearPin();
            setCoordText("");
            routeFromPin();
        });
        RoundButton find = UI.withIcon(UI.subtle("Look up address online"), Icons.Kind.SEARCH);
        find.addActionListener(e -> lookUpAddress());
        find.setToolTipText("Opens the address in OpenStreetMap in your browser. Right-click the spot there to copy its coordinates.");
        JPanel btns = UI.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.add(find);
        btns.add(clearPin);
        put(left, l, btns, 0, y++, 2, 12, 0);
        put(left, l, UI.field("Region", regionBox), 0, y, 1, 8, 12);
        put(left, l, UI.field("Responding fire station", stationBox), 1, y++, 1, 8, 0);
        put(left, l, routeHint, 0, y++, 2, 8, 0);
        put(left, l, UI.paragraph("Click the map to drop the pin: the nearest fire station and its region are filled in "
                + "for you. You can change them. Drag to move the map, scroll to zoom.", 330, 12, MUTED), 0, y++, 2, 0, 0);
        l.weighty = 1;
        JPanel spacer = UI.transparent(null);
        put(left, l, spacer, 0, y, 2, 0, 0);

        c.gridx = 0; c.gridy = 0; c.weightx = 0.42; c.weighty = 1;
        c.insets = new Insets(0, 0, 0, 22);
        p.add(left, c);

        map.setPreferredSize(new Dimension(420, 340));
        c.gridx = 1; c.weightx = 0.58; c.insets = new Insets(0, 0, 0, 0);
        p.add(map, c);
        return p;
    }

    // ---- region and station routing

    private static Object[] regionItems() {
        Object[] items = new Object[GhanaRegion.values().length + 1];
        items[0] = NO_REGION;
        System.arraycopy(GhanaRegion.values(), 0, items, 1, GhanaRegion.values().length);
        return items;
    }

    private GhanaRegion selectedRegion() {
        Object o = regionBox.getSelectedItem();
        return o instanceof GhanaRegion ? (GhanaRegion) o : null;
    }

    private Station selectedStation() {
        Object o = stationBox.getSelectedItem();
        return o instanceof Station ? (Station) o : null;
    }

    /** Lists the stations of one region (or all stations when no region is chosen). */
    private void fillStations(GhanaRegion region) {
        boolean was = syncingRoute;
        syncingRoute = true;
        stationBox.removeAllItems();
        stationBox.addItem(NO_STATION);
        for (Station st : region == null ? GhanaStations.ALL : GhanaStations.inRegion(region)) stationBox.addItem(st);
        syncingRoute = was;
    }

    /** Called when the map pin moves: pick the nearest station and its region. */
    private void routeFromPin() {
        Double[] pin = map.pin();
        if (pin == null) {
            routeHint.setText(" ");
            map.setResponder(selectedStation());
            return;
        }
        Station st = GhanaStations.nearest(pin[0], pin[1]);
        syncingRoute = true;
        regionBox.setSelectedItem(st.region());
        fillStations(st.region());
        stationBox.setSelectedItem(st);
        syncingRoute = false;
        map.setResponder(st);
        updateRouteHint();
    }

    private void regionChosen() {
        GhanaRegion r = selectedRegion();
        fillStations(r);
        Station pick = null;
        Double[] pin = map.pin();
        if (r != null) {
            double best = Double.MAX_VALUE;
            for (Station st : GhanaStations.inRegion(r)) {
                double d = pin == null ? 0 : GhanaStations.distanceKm(st, pin[0], pin[1]);
                if (pick == null || d < best) {
                    pick = st;
                    best = d;
                }
            }
        }
        syncingRoute = true;
        stationBox.setSelectedItem(pick == null ? NO_STATION : pick);
        syncingRoute = false;
        map.setResponder(pick);
        map.showStation(pin == null ? pick : null);
        updateRouteHint();
        suggestUnits();
        refreshErrors();
    }

    private void stationChosen() {
        Station st = selectedStation();
        if (st != null && st.region() != selectedRegion()) {
            syncingRoute = true;
            regionBox.setSelectedItem(st.region());
            syncingRoute = false;
        }
        map.setResponder(st);
        if (map.pin() == null) map.showStation(st);
        updateRouteHint();
        suggestUnits();
    }

    private void updateRouteHint() {
        Station st = selectedStation();
        Double[] pin = map.pin();
        if (st == null) {
            routeHint.setText(pin == null ? "No station chosen yet." : "Choose the station that should respond.");
        } else if (pin == null) {
            routeHint.setText("Alert goes to " + st.name() + ", " + st.region().fullName() + ".");
        } else {
            routeHint.setText(String.format(Locale.ENGLISH, "Alert goes to %s, %s (%.1f km from the pin).",
                    st.name(), st.region().fullName(), GhanaStations.distanceKm(st, pin[0], pin[1])));
        }
    }

    private void lookUpAddress() {
        String q = (address.getText().trim() + " " + area.getText().trim()).trim();
        if (q.isEmpty()) {
            UI.info(this, "Type the address first, then try again.");
            return;
        }
        browse("https://www.openstreetmap.org/search?query=" + URLEncoder.encode(q, StandardCharsets.UTF_8));
    }

    private void browse(String url) {
        try {
            if (java.awt.Desktop.isDesktopSupported()) java.awt.Desktop.getDesktop().browse(new URI(url));
            else UI.info(this, "Open this address in a browser:\n" + url);
        } catch (Exception ex) {
            UI.info(this, "Open this address in a browser:\n" + url);
        }
    }

    private void pinMoved() {
        Double[] p = map.pin();
        setCoordText(p == null ? "" : String.format(Locale.ENGLISH, "%.5f, %.5f", p[0], p[1]));
        touched.add(coordField);
        refreshErrors();
        routeFromPin();
        suggestUnits();
    }

    private void setCoordText(String text) {
        syncingCoords = true;
        coordField.setText(text);
        syncingCoords = false;
        refreshErrors();
    }

    private void coordsTyped() {
        if (syncingCoords) return;
        Double[] parsed = parseCoords(coordField.getText());
        if (parsed != null) {
            map.setPin(parsed[0], parsed[1]);
            map.centerOnPin();
            routeFromPin();
        } else if (coordField.getText().trim().isEmpty()) {
            routeFromPin();
        }
    }

    private static Double[] parseCoords(String text) {
        Matcher m = COORDS.matcher(text);
        if (!m.matches()) return null;
        double lat = Double.parseDouble(m.group(1)), lon = Double.parseDouble(m.group(2));
        if (lat < -90 || lat > 90 || lon < -180 || lon > 180) return null;
        return new Double[]{lat, lon};
    }

    // ================================================================ step 2: emergency

    private JPanel buildEmergencyStep() {
        JPanel p = UI.transparent(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.weightx = 1;
        int y = 0;
        put(p, c, section(Icons.Kind.PHONE, "Caller"), 0, y++, 2, 12, 0);
        put(p, c, UI.field("Caller name", callerName), 0, y, 1, 2, 16);
        put(p, c, UI.field("Phone number *", callerPhone), 1, y++, 1, 2, 0);
        put(p, c, new JLabel(" "), 0, y, 1, 8, 16);
        put(p, c, errPhone, 1, y++, 1, 8, 0);

        put(p, c, section(Icons.Kind.FLAME, "What kind of emergency?"), 0, y++, 2, 12, 0);
        JPanel types = UI.transparent(new GridLayout(0, 4, 10, 10));
        ButtonGroup tg = new ButtonGroup();
        for (IncidentType t : IncidentType.values()) {
            Chip chip = new Chip(t.label(), ACCENT);
            chip.addActionListener(e -> chooseType(t, true));
            tg.add(chip);
            typeChips.add(chip);
            types.add(chip);
        }
        put(p, c, types, 0, y++, 2, 18, 0);

        put(p, c, section(Icons.Kind.ALERT, "How serious is it?"), 0, y++, 2, 12, 0);
        JPanel sev = UI.transparent(new GridLayout(1, 4, 10, 0));
        ButtonGroup sg = new ButtonGroup();
        for (Severity s : Severity.values()) {
            Chip chip = new Chip(s.label(), severityColor(s));
            chip.addActionListener(e -> chooseSeverity(s, true));
            sg.add(chip);
            severityChips.add(chip);
            sev.add(chip);
        }
        put(p, c, sev, 0, y++, 2, 6, 0);
        put(p, c, severityHint, 0, y++, 2, 14, 0);
        put(p, c, trapped, 0, y++, 2, 0, 0);
        c.weighty = 1;
        put(p, c, UI.transparent(null), 0, y, 2, 0, 0);
        return p;
    }

    private void chooseType(IncidentType t, boolean byUser) {
        selectedType = t;
        typeChips.get(t.ordinal()).setSelected(true);
        if (!severityChosenByUser) {
            Severity suggested = suggestedSeverity(t);
            if (trapped.isSelected() && suggested.compareTo(Severity.HIGH) < 0) suggested = Severity.HIGH;
            chooseSeverity(suggested, false);
            severityHint.setText("Suggested for " + t.label() + ": " + suggested.label() + ". Pick another level if it is different.");
        }
        if (byUser) suggestUnits();
    }

    private void chooseSeverity(Severity s, boolean byUser) {
        selectedSeverity = s;
        severityChips.get(s.ordinal()).setSelected(true);
        if (byUser) {
            severityChosenByUser = true;
            severityHint.setText(s.compareTo(Severity.HIGH) >= 0
                    ? s.label() + " incidents raise an alert on screen when they are logged." : " ");
        }
    }

    private static Severity suggestedSeverity(IncidentType t) {
        switch (t) {
            case STRUCTURE_FIRE: case GAS_LEAK: case HAZMAT: case RESCUE: return Severity.HIGH;
            case OTHER: return Severity.LOW;
            default: return Severity.MEDIUM;
        }
    }

    // ================================================================ step 3: details

    private JPanel buildDetailsStep() {
        JPanel p = UI.transparent(new BorderLayout(22, 0));

        JPanel left = UI.transparent(new GridBagLayout());
        GridBagConstraints l = new GridBagConstraints();
        l.fill = GridBagConstraints.HORIZONTAL;
        l.anchor = GridBagConstraints.NORTHWEST;
        l.weightx = 1;
        int y = 0;
        put(left, l, section(Icons.Kind.NOTE, "What is happening?"), 0, y++, 1, 12, 0);
        put(left, l, UI.field("Description *", UI.areaScroll(description)), 0, y++, 1, 2, 0);
        put(left, l, errDescription, 0, y++, 1, 16, 0);

        put(left, l, section(Icons.Kind.DOWNLOAD, "Photos (optional)"), 0, y++, 1, 10, 0);
        RoundButton add = UI.subtle("Add photos...");
        add.addActionListener(e -> choosePhotos());
        JPanel addRow = UI.transparent(new FlowLayout(FlowLayout.LEFT, 10, 0));
        addRow.add(add);
        addRow.add(photoCount);
        put(left, l, addRow, 0, y++, 1, 10, 0);
        put(left, l, photoGrid, 0, y++, 1, 0, 0);
        l.weighty = 1;
        JPanel filler = UI.transparent(null);
        put(left, l, filler, 0, y, 1, 0, 0);
        p.add(UI.scroll(wrapTop(left), PANEL), BorderLayout.CENTER);
        p.add(buildDispatch(), BorderLayout.EAST);
        renderPhotos();
        return p;
    }

    private static JPanel wrapTop(JComponent c) {
        JPanel w = new JPanel(new BorderLayout());
        w.setOpaque(false);
        w.add(c, BorderLayout.NORTH);
        return w;
    }

    private void choosePhotos() {
        if (photoFiles.size() >= PhotoStore.MAX_PHOTOS) {
            UI.info(this, "You can attach up to " + PhotoStore.MAX_PHOTOS + " photos to one incident.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose photos");
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileFilter(new FileNameExtensionFilter("Pictures (JPG, PNG, GIF, BMP)", "jpg", "jpeg", "png", "gif", "bmp"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        List<String> failed = new ArrayList<>();
        for (File f : chooser.getSelectedFiles()) {
            if (photoFiles.size() >= PhotoStore.MAX_PHOTOS) {
                failed.add("Only " + PhotoStore.MAX_PHOTOS + " photos fit on one incident, so " + f.getName() + " was skipped.");
                continue;
            }
            if (photoFiles.contains(f)) continue;
            try {
                thumbs.put(f, PhotoStore.scaled(PhotoStore.read(f), 220));
                photoFiles.add(f);
            } catch (IOException | RuntimeException ex) {
                failed.add(f.getName() + ": " + ex.getMessage());
            }
        }
        renderPhotos();
        if (!failed.isEmpty()) UI.error(this, String.join("\n", failed));
    }

    private void renderPhotos() {
        photoGrid.removeAll();
        for (File f : photoFiles) {
            BufferedImage img = thumbs.get(f);
            JPanel cell = UI.transparent(new BorderLayout(0, 4));
            JLabel pic = new JLabel(new ImageIcon(fit(img, 130, 92)));
            pic.setBorder(javax.swing.BorderFactory.createLineBorder(EDGE_SOFT));
            RoundButton remove = UI.subtle("Remove");
            remove.setBorder(new EmptyBorder(4, 10, 4, 10));
            remove.setFont(font(Font.BOLD, 12));
            remove.addActionListener(e -> {
                photoFiles.remove(f);
                thumbs.remove(f);
                renderPhotos();
            });
            cell.add(pic, BorderLayout.CENTER);
            cell.add(remove, BorderLayout.SOUTH);
            photoGrid.add(cell);
        }
        photoCount.setText(photoFiles.isEmpty() ? "No photos added" : photoFiles.size() + " of " + PhotoStore.MAX_PHOTOS + " photos");
        photoGrid.revalidate();
        photoGrid.repaint();
    }

    private static BufferedImage fit(BufferedImage src, int w, int h) {
        double k = Math.min((double) w / src.getWidth(), (double) h / src.getHeight());
        return PhotoStore.scaled(src, (int) Math.max(1, Math.round(Math.max(src.getWidth(), src.getHeight()) * k)));
    }

    private JPanel buildDispatch() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12), 22, PANEL_ALT, EDGE_SOFT, 16);
        card.setPreferredSize(new Dimension(340, 10));
        JPanel head = UI.transparent(new BorderLayout(0, 4));
        JLabel title = UI.bold("Units to dispatch", 18, WHITE);
        title.setIcon(Icons.of(Icons.Kind.TRUCK, 22, ACCENT));
        title.setIconTextGap(10);
        head.add(title, BorderLayout.NORTH);
        head.add(UI.paragraph("Suggested units are ticked automatically from the incident type. Change them if needed.",
                280, 13, MUTED), BorderLayout.CENTER);
        card.add(head, BorderLayout.NORTH);

        unitChecks.setLayout(new BoxLayout(unitChecks, BoxLayout.Y_AXIS));
        JPanel holder = UI.transparent(new BorderLayout());
        holder.add(unitChecks, BorderLayout.NORTH);
        card.add(UI.scroll(holder, PANEL_ALT), BorderLayout.CENTER);
        JPanel foot = UI.transparent(new BorderLayout(0, 2));
        foot.add(unitHint, BorderLayout.NORTH);
        foot.add(errUnits, BorderLayout.SOUTH);
        card.add(foot, BorderLayout.SOUTH);
        return card;
    }

    private void rebuildUnits() {
        unitChecks.removeAll();
        unitBoxes.clear();
        List<Unit> free = app.incidents().availableUnits();
        if (free.isEmpty()) {
            unitChecks.add(UI.paragraph("No units are available right now. You can still log the incident and dispatch later.",
                    280, 13, AMBER));
        }
        for (Unit u : free) {
            JCheckBox box = new JCheckBox("<html><b>" + UI.escape(u.getCallSign()) + "</b><br><font color='#9EA5B4'>"
                    + UI.escape(u.getType().label() + " \u2022 " + u.getStation()) + "</font></html>");
            box.setOpaque(false);
            box.setForeground(WHITE);
            box.setFont(font(Font.PLAIN, 14));
            box.setFocusPainted(false);
            box.setBorder(new EmptyBorder(6, 0, 6, 0));
            box.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.addActionListener(e -> updateHint());
            unitBoxes.put(u.getId(), box);
            unitChecks.add(box);
        }
        unitChecks.add(Box.createVerticalStrut(4));
        unitChecks.revalidate();
        unitChecks.repaint();
    }

    private void suggestUnits() {
        List<String> picks = app.incidents().recommendedUnits(selectedType, trapped.isSelected(),
                selectedStation() == null ? null : selectedStation().name());
        unitBoxes.forEach((id, box) -> box.setSelected(picks.contains(id)));
        updateHint();
    }

    private void updateHint() {
        int n = selectedUnits().size();
        unitHint.setText(n == 0 ? "No units selected" : n + (n == 1 ? " unit" : " units") + " selected");
        errUnits.setText(" ");
    }

    private List<String> selectedUnits() {
        List<String> ids = new ArrayList<>();
        unitBoxes.forEach((id, box) -> { if (box.isSelected()) ids.add(id); });
        return ids;
    }

    // ================================================================ step 4: review

    private JPanel buildReviewStep() {
        JPanel p = UI.transparent(new BorderLayout(0, 12));
        reviewBody.setLayout(new BoxLayout(reviewBody, BoxLayout.Y_AXIS));
        p.add(UI.scroll(wrapTop(reviewBody), PANEL), BorderLayout.CENTER);
        return p;
    }

    private void renderReview() {
        reviewBody.removeAll();
        reviewBody.add(reviewSection("Location", LOCATION, new String[][]{
                {"Address", address.getText().trim()},
                {"Area / landmark", join(area.getText().trim(), landmark.getText().trim())},
                {"Region", selectedRegion() == null ? "Not set" : selectedRegion().fullName()},
                {"Responding station", selectedStation() == null ? "Not chosen" : selectedStation().name()},
                {"Map pin", coordField.getText().trim().isEmpty() ? "Not set" : coordField.getText().trim()}}));
        reviewBody.add(Box.createVerticalStrut(12));
        reviewBody.add(reviewSection("Emergency", EMERGENCY, new String[][]{
                {"Type", selectedType.label()},
                {"Severity", selectedSeverity.label() + (selectedSeverity.compareTo(Severity.HIGH) >= 0 ? "  (raises an alert)" : "")},
                {"People trapped", trapped.isSelected() ? "YES" : "No"},
                {"Caller", join(callerName.getText().trim(), callerPhone.getText().trim())}}));
        reviewBody.add(Box.createVerticalStrut(12));
        List<String> names = new ArrayList<>();
        for (String id : selectedUnits()) app.incidents().unit(id).ifPresent(u -> names.add(u.getCallSign()));
        reviewBody.add(reviewSection("Details", DETAILS, new String[][]{
                {"Description", description.getText().trim()},
                {"Photos", photoFiles.isEmpty() ? "None" : photoFiles.size() + " attached"},
                {"Units to dispatch", names.isEmpty() ? "None selected" : String.join(", ", names)}}));
        reviewBody.add(Box.createVerticalStrut(12));
        JLabel auto = UI.label("Date, time and your name (" + app.user().signature() + ") are recorded automatically when you log the incident.",
                13, MUTED);
        reviewBody.add(auto);
        for (Component comp : reviewBody.getComponents()) ((JComponent) comp).setAlignmentX(Component.LEFT_ALIGNMENT);
        reviewBody.revalidate();
        reviewBody.repaint();
    }

    private static String join(String a, String b) {
        if (a.isEmpty()) return b.isEmpty() ? "-" : b;
        return b.isEmpty() ? a : a + "  \u2022  " + b;
    }

    private JPanel reviewSection(String title, int editStep, String[][] rows) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 8), 18, PANEL_ALT, EDGE_SOFT, 14);
        JPanel head = UI.transparent(new BorderLayout());
        head.add(UI.bold(title.toUpperCase(), 12, ACCENT), BorderLayout.WEST);
        RoundButton edit = UI.subtle("Edit");
        edit.setBorder(new EmptyBorder(4, 14, 4, 14));
        edit.setFont(font(Font.BOLD, 12));
        edit.addActionListener(e -> showStep(editStep));
        head.add(edit, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);
        JPanel grid = UI.transparent(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(2, 0, 2, 16);
        for (int i = 0; i < rows.length; i++) {
            c.gridy = i; c.gridx = 0; c.weightx = 0;
            grid.add(UI.bold(rows[i][0], 13, MUTED), c);
            c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
            grid.add(UI.paragraph(rows[i][1].isEmpty() ? "-" : rows[i][1], 520, 14, WHITE), c);
            c.fill = GridBagConstraints.NONE;
        }
        card.add(grid, BorderLayout.CENTER);
        return card;
    }

    // ================================================================ validation

    private List<String> problems(int forStep) {
        List<String> out = new ArrayList<>();
        switch (forStep) {
            case LOCATION:
                if (address.getText().trim().length() < 3) out.add("Enter the address of the emergency.");
                if (!coordField.getText().trim().isEmpty() && parseCoords(coordField.getText()) == null) {
                    out.add("Coordinates should look like 5.6037, -0.1870.");
                }
                if (selectedRegion() == null && parseCoords(coordField.getText()) == null) {
                    out.add("Choose the region, or drop a pin on the map, so the right fire station is alerted.");
                }
                break;
            case EMERGENCY:
                String phone = callerPhone.getText().trim();
                if (phone.isEmpty()) out.add("Enter the caller's phone number.");
                else if (!PHONE.matcher(phone).matches()) out.add("The phone number doesn't look right.");
                break;
            case DETAILS:
                if (description.getText().trim().length() < 10) out.add("Describe what is happening (at least 10 characters).");
                break;
            default:
        }
        return out;
    }

    /** Shows or hides the red messages under the fields: only for fields the person has already visited or tried to pass. */
    private void refreshErrors() {
        errAddress.setText(msg(address, LOCATION, address.getText().trim().length() < 3, "Enter the address of the emergency."));
        errCoords.setText(msg(coordField, LOCATION,
                !coordField.getText().trim().isEmpty() && parseCoords(coordField.getText()) == null,
                "Coordinates should look like 5.6037, -0.1870."));
        String phone = callerPhone.getText().trim();
        errPhone.setText(msg(callerPhone, EMERGENCY, phone.isEmpty() || !PHONE.matcher(phone).matches(),
                phone.isEmpty() ? "Enter the caller's phone number." : "The phone number doesn't look right."));
        String d = description.getText().trim();
        errDescription.setText(msg(description, DETAILS, d.length() < 10,
                "Describe what is happening (" + Math.max(0, 10 - d.length()) + " more characters needed)."));
        int left = problems(step).size();
        navStatus.setText(step == REVIEW ? " " : left == 0 ? "This step is complete" : left + (left == 1 ? " thing" : " things") + " to fill in");
        navStatus.setForeground(left == 0 ? SUCCESS : MUTED);
    }

    private String msg(JComponent field, int stepNo, boolean bad, String text) {
        return bad && (touched.contains(field) || attempted[stepNo]) ? "\u2022 " + text : " ";
    }

    private static JLabel errorLabel() {
        return UI.label(" ", 12, DANGER);
    }

    private void watch(JTextField f, JLabel unused) {
        f.getDocument().addDocumentListener(new SimpleDoc(this::refreshErrors));
        f.addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) { touched.add(f); refreshErrors(); }
        });
    }

    private void watchArea(JTextArea a, JLabel unused) {
        a.getDocument().addDocumentListener(new SimpleDoc(this::refreshErrors));
        a.addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) { touched.add(a); refreshErrors(); }
        });
    }

    // ================================================================ submit

    private void submit(boolean dispatch) {
        for (int s = LOCATION; s <= DETAILS; s++) {
            attempted[s] = true;
            if (!problems(s).isEmpty()) {
                refreshErrors();
                showStep(s);
                UI.error(this, String.join("\n", problems(s)));
                return;
            }
        }
        List<String> units = dispatch ? selectedUnits() : new ArrayList<>();
        if (dispatch && units.isEmpty()) {
            showStep(DETAILS);
            errUnits.setText("\u2022 Tick at least one unit, or use \"Log without dispatching\".");
            return;
        }
        Double[] pin = parseCoords(coordField.getText());
        try {
            Incident inc = app.incidents().logIncident(selectedType, selectedSeverity,
                    address.getText(), area.getText(), landmark.getText(), callerName.getText(), callerPhone.getText().trim(),
                    description.getText(), trapped.isSelected(), units, app.user(),
                    pin == null ? null : pin[0], pin == null ? null : pin[1], new ArrayList<>(photoFiles),
                    selectedRegion(), selectedStation() == null ? null : selectedStation().name());
            showDone(inc, units.size());
        } catch (IOException | RuntimeException ex) {
            UI.error(this, "The incident could not be saved: " + ex.getMessage());
        }
    }

    // ================================================================ confirmation

    private JPanel buildDone() {
        RoundedPanel card = new RoundedPanel(new GridBagLayout(), 24, PANEL, EDGE_SOFT, 30);
        JPanel box = UI.transparent(null);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JLabel tick = new JLabel(Icons.of(Icons.Kind.CHECK, 64, SUCCESS));
        JLabel head = UI.bold("Incident logged", 22, WHITE);
        for (JComponent j : new JComponent[]{tick, head, doneId, doneLine, doneAlert}) j.setAlignmentX(Component.CENTER_ALIGNMENT);
        doneLine.setHorizontalAlignment(JLabel.CENTER);

        RoundButton pdf = UI.withIcon(UI.primary("Export PDF report"), Icons.Kind.DOWNLOAD).large();
        pdf.addActionListener(e -> exportPdf());
        RoundButton open = UI.subtle("Open incident");
        open.addActionListener(e -> { if (lastLogged != null) app.openIncident(lastLogged.getId()); });
        RoundButton another = UI.subtle("Log another incident");
        another.addActionListener(e -> clear());
        JPanel buttons = UI.transparent(new FlowLayout(FlowLayout.CENTER, 12, 0));
        RoundButton notify = UI.withIcon(UI.primary("Notify station"), Icons.Kind.PHONE).large();
        notify.addActionListener(e -> { if (lastLogged != null) StationNoticeDialog.show(this, app, lastLogged); });
        buttons.add(notify);
        buttons.add(pdf);
        buttons.add(open);
        buttons.add(another);
        buttons.setAlignmentX(Component.CENTER_ALIGNMENT);

        box.add(tick);
        box.add(Box.createVerticalStrut(10));
        box.add(head);
        box.add(Box.createVerticalStrut(6));
        box.add(centered(UI.label("Reference number", 13, MUTED)));
        box.add(doneId);
        box.add(Box.createVerticalStrut(8));
        box.add(doneLine);
        box.add(Box.createVerticalStrut(8));
        box.add(doneAlert);
        box.add(Box.createVerticalStrut(26));
        box.add(buttons);
        card.add(box);
        return card;
    }

    private static JComponent centered(JComponent c) {
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
        return c;
    }

    private void showDone(Incident inc, int unitCount) {
        lastLogged = inc;
        showingDone = true;
        doneId.setText(inc.getId());
        doneLine.setText("<html><div style='text-align:center'>" + UI.escape(inc.getType().label()) + " at " + UI.escape(inc.fullLocation())
                + "<br>" + (unitCount == 0 ? "No units dispatched yet." : unitCount + (unitCount == 1 ? " unit" : " units") + " dispatched.")
                + (inc.getStation().isEmpty() ? "" : "<br>Alert routed to " + UI.escape(inc.getStation()) + (inc.getRegion() == null ? "" : ", " + UI.escape(inc.getRegion().fullName())) + ".")
                + (inc.getPhotos().isEmpty() ? "" : " " + inc.getPhotos().size() + (inc.getPhotos().size() == 1 ? " photo" : " photos") + " attached.")
                + "</div></html>");
        doneAlert.setText(inc.getSeverity().compareTo(Severity.HIGH) >= 0
                ? inc.getSeverity().label().toUpperCase() + " INCIDENT - an alert has been raised on screen." : " ");
        rootCards.show(root, "done");
        app.refreshBadges();
    }

    private void exportPdf() {
        if (lastLogged == null) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save incident report as PDF");
        chooser.setFileFilter(new FileNameExtensionFilter("PDF document (*.pdf)", "pdf"));
        chooser.setSelectedFile(new File(lastLogged.getId() + "-report.pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = chooser.getSelectedFile();
        if (!f.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) f = new File(f.getParentFile(), f.getName() + ".pdf");
        try {
            Exporter.exportPdf(lastLogged, app.incidents().units(), f.toPath(), rel -> app.incidents().photoPath(rel));
            if (javax.swing.JOptionPane.showConfirmDialog(this, "Report saved to:\n" + f.getAbsolutePath() + "\n\nOpen it now?",
                    "Report saved", javax.swing.JOptionPane.YES_NO_OPTION) == javax.swing.JOptionPane.YES_OPTION
                    && java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(f);
            }
        } catch (IOException | UnsupportedOperationException ex) {
            UI.error(this, "Could not save or open the report: " + ex.getMessage());
        }
    }

    // ================================================================ reset and page hooks

    private void clear() {
        callerName.setText("");
        callerPhone.setText("");
        address.setText("");
        area.setText("");
        landmark.setText("");
        description.setText("");
        trapped.setSelected(false);
        map.clearPin();
        setCoordText("");
        syncingRoute = true;
        regionBox.setSelectedIndex(0);
        fillStations(null);
        stationBox.setSelectedIndex(0);
        syncingRoute = false;
        map.setResponder(null);
        routeHint.setText(" ");
        photoFiles.clear();
        thumbs.clear();
        renderPhotos();
        touched.clear();
        java.util.Arrays.fill(attempted, false);
        severityChosenByUser = false;
        chooseType(IncidentType.STRUCTURE_FIRE, false);
        rebuildUnits();
        suggestUnits();
        lastLogged = null;
        showingDone = false;
        rootCards.show(root, "form");
        showStep(LOCATION);
    }

    @Override
    public void onShow() {
        if (showingDone) {
            clear();
            return;
        }
        List<String> ticked = selectedUnits();
        rebuildUnits();
        if (ticked.isEmpty()) suggestUnits();
        else unitBoxes.forEach((id, box) -> box.setSelected(ticked.contains(id)));
        updateHint();
        showStep(step);
    }

    // ================================================================ small helpers

    private static JComponent section(Icons.Kind icon, String text) {
        JLabel l = UI.bold(text.toUpperCase(), 12, ACCENT);
        l.setIcon(Icons.of(icon, 16, ACCENT));
        l.setIconTextGap(8);
        return l;
    }

    private static void put(JPanel p, GridBagConstraints c, JComponent comp, int x, int y, int w, int bottom, int right) {
        c.gridx = x;
        c.gridy = y;
        c.gridwidth = w;
        c.insets = new Insets(0, 0, bottom, right);
        p.add(comp, c);
    }

    private static final class SimpleDoc implements DocumentListener {
        private final Runnable r;
        SimpleDoc(Runnable r) { this.r = r; }
        @Override public void insertUpdate(DocumentEvent e) { r.run(); }
        @Override public void removeUpdate(DocumentEvent e) { r.run(); }
        @Override public void changedUpdate(DocumentEvent e) { r.run(); }
    }

    /** A big rounded toggle button for picking one option (incident type or severity). */
    private static final class Chip extends JToggleButton {
        private final Color accent;

        Chip(String text, Color accent) {
            super("<html><center>" + UI.escape(text) + "</center></html>");
            this.accent = accent;
            setFont(font(Font.BOLD, 13));
            setForeground(WHITE);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setBorder(new EmptyBorder(12, 10, 12, 10));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setRolloverEnabled(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean on = isSelected();
            Color fill = on ? accent : (getModel().isRollover() ? PANEL_ALT.brighter() : PANEL_ALT);
            g2.setColor(on ? new Color(fill.getRed(), fill.getGreen(), fill.getBlue(), 235) : fill);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
            g2.setColor(on ? Color.WHITE : EDGE_SOFT);
            g2.setStroke(new BasicStroke(on ? 2f : 1f));
            g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 14, 14));
            if (isFocusOwner()) {
                g2.setColor(ACCENT);
                g2.draw(new RoundRectangle2D.Float(3, 3, getWidth() - 6, getHeight() - 6, 10, 10));
            }
            g2.dispose();
            setForeground(on && luminance(accent) > 150 ? BG : WHITE);
            super.paintComponent(g);
        }

        private static double luminance(Color c) {
            return 0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue();
        }
    }

    /** The row of numbered steps at the top of the wizard. */
    private final class Stepper extends JComponent {
        private int current;

        Stepper() {
            setPreferredSize(new Dimension(100, 56));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    int w = getWidth() / STEP_NAMES.length;
                    int target = Math.min(STEP_NAMES.length - 1, e.getX() / Math.max(1, w));
                    if (target < current) showStep(target);   // only back to steps already done
                }
            });
        }

        void setStep(int s) {
            current = s;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int n = STEP_NAMES.length, w = getWidth() / n, cy = 18, r = 15;
            for (int i = 0; i < n; i++) {
                int cx = w * i + w / 2;
                if (i > 0) {
                    g.setColor(i <= current ? ACCENT : EDGE_SOFT);
                    g.setStroke(new BasicStroke(3f));
                    g.drawLine(w * (i - 1) + w / 2 + r + 4, cy, cx - r - 4, cy);
                }
                boolean done = i < current, now = i == current;
                g.setColor(now ? PRIMARY : done ? ACCENT : PANEL_ALT);
                g.fillOval(cx - r, cy - r, r * 2, r * 2);
                g.setColor(now || done ? WHITE : EDGE);
                g.setStroke(new BasicStroke(1.5f));
                g.drawOval(cx - r, cy - r, r * 2, r * 2);
                g.setFont(font(Font.BOLD, 14));
                String num = done ? "\u2713" : String.valueOf(i + 1);
                FontMetrics fm = g.getFontMetrics();
                g.setColor(now || done ? WHITE : MUTED);
                g.drawString(num, cx - fm.stringWidth(num) / 2, cy + fm.getAscent() / 2 - 1);
                g.setFont(font(Font.BOLD, 12));
                fm = g.getFontMetrics();
                g.setColor(now ? WHITE : MUTED);
                g.drawString(STEP_NAMES[i], cx - fm.stringWidth(STEP_NAMES[i]) / 2, cy + r + 17);
            }
            g.dispose();
        }
    }
}
