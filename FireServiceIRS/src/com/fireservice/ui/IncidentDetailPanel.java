package com.fireservice.ui;

import com.fireservice.model.Cause;
import com.fireservice.model.Incident;
import com.fireservice.model.IncidentStatus;
import com.fireservice.model.Role;
import com.fireservice.model.TimelineEntry;
import com.fireservice.model.Unit;
import com.fireservice.model.UnitStatus;
import com.fireservice.service.Exporter;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static com.fireservice.ui.Theme.*;

/** Everything about one incident, and the buttons that move it through its life cycle. */
class IncidentDetailPanel extends JPanel implements Page {
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);

    private final Portal app;
    private String incidentId;
    private Incident incident;

    private final JLabel title = UI.bold(" ", 28, WHITE);
    private final JLabel subtitle = UI.label(" ", 16, MUTED);
    private final JPanel pills = UI.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JPanel actions = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    private final Steps steps = new Steps();
    private final JPanel leftColumn = UI.transparent(null);
    private final JPanel unitsList = UI.transparent(null);
    private final JPanel timelineList = UI.transparent(null);
    private final JTextField note = UI.textField(500);

    IncidentDetailPanel(Portal app) {
        super(new BorderLayout(0, 18));
        this.app = app;
        setBackground(BG);
        setBorder(new EmptyBorder(22, 30, 24, 30));

        // ---- header
        RoundedPanel header = new RoundedPanel(new BorderLayout(0, 18), 22, PANEL, EDGE_SOFT, 16);
        JPanel top = UI.transparent(new BorderLayout(20, 0));
        JPanel titles = UI.transparent(new BorderLayout(0, 6));
        JPanel titleRow = UI.transparent(new FlowLayout(FlowLayout.LEFT, 14, 0));
        titleRow.add(title);
        titleRow.add(pills);
        titles.add(titleRow, BorderLayout.NORTH);
        subtitle.setBorder(new EmptyBorder(0, 14, 0, 0));
        titles.add(subtitle, BorderLayout.CENTER);
        top.add(titles, BorderLayout.CENTER);
        actions.setBorder(new EmptyBorder(14, 0, 0, 0));
        top.add(actions, BorderLayout.SOUTH);
        header.add(top, BorderLayout.NORTH);
        header.add(steps, BorderLayout.CENTER);

        // ---- body
        leftColumn.setLayout(new BoxLayout(leftColumn, BoxLayout.Y_AXIS));
        unitsList.setLayout(new BoxLayout(unitsList, BoxLayout.Y_AXIS));
        timelineList.setLayout(new BoxLayout(timelineList, BoxLayout.Y_AXIS));

        RoundedPanel unitsCard = sectionCard("Units", Icons.Kind.TRUCK);
        unitsCard.add(unitsList, BorderLayout.CENTER);

        RoundedPanel timelineCard = sectionCard("Timeline", Icons.Kind.NOTE);
        JPanel addNote = UI.transparent(new BorderLayout(8, 0));
        note.setToolTipText("e.g. Water supply established from hydrant on Palm Ave");
        note.addActionListener(e -> addNote());
        RoundButton add = UI.primary("Add note");
        add.addActionListener(e -> addNote());
        addNote.add(note, BorderLayout.CENTER);
        addNote.add(add, BorderLayout.EAST);
        JPanel tl = UI.transparent(new BorderLayout(0, 12));
        tl.add(addNote, BorderLayout.NORTH);
        tl.add(timelineList, BorderLayout.CENTER);
        timelineCard.add(tl, BorderLayout.CENTER);

        JPanel rightColumn = UI.transparent(null);
        rightColumn.setLayout(new BoxLayout(rightColumn, BoxLayout.Y_AXIS));
        unitsCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        timelineCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        rightColumn.add(unitsCard);
        rightColumn.add(Box.createVerticalStrut(18));
        rightColumn.add(timelineCard);
        rightColumn.add(Box.createVerticalGlue());
        rightColumn.setPreferredSize(new Dimension(450, 10));

        JPanel leftHolder = UI.transparent(new BorderLayout());
        leftHolder.add(leftColumn, BorderLayout.NORTH);

        JPanel body = UI.transparent(new BorderLayout(18, 0));
        body.add(leftHolder, BorderLayout.CENTER);
        body.add(rightColumn, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    private static RoundedPanel sectionCard(String title, Icons.Kind icon) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14), 20, PANEL, EDGE_SOFT, 16);
        JLabel t = UI.bold(title, 17, WHITE);
        t.setIcon(Icons.of(icon, 20, ACCENT));
        t.setIconTextGap(10);
        card.add(t, BorderLayout.NORTH);
        return card;
    }

    void setIncident(String id) {
        this.incidentId = id;
    }

    @Override
    public void onShow() {
        Optional<Incident> found = app.incidents().find(incidentId);
        if (found.isEmpty()) {
            UI.error(this, "Incident " + incidentId + " was not found.");
            app.showPage(Portal.INCIDENTS);
            return;
        }
        incident = found.get();
        render();
    }

    // ------------------------------------------------------------------ render

    private void render() {
        Incident i = incident;
        title.setText(i.getId());
        subtitle.setText(i.getType().label() + "   •   " + i.fullLocation());
        pills.removeAll();
        pills.add(new UI.Pill(i.getSeverity().label(), severityColor(i.getSeverity())));
        pills.add(new UI.Pill(i.getStatus().label(), statusColor(i.getStatus())));
        if (i.isPeopleTrapped()) pills.add(new UI.Pill("People trapped", DANGER));
        steps.setIncident(i);
        renderActions();
        renderLeft();
        renderUnits();
        renderTimeline();
        revalidate();
        repaint();
    }

    private void renderActions() {
        actions.removeAll();
        Role role = app.user().getRole();
        IncidentStatus s = incident.getStatus();
        if (s.isActive() && role.canDispatch()) {
            actions.add(button(UI.withIcon(s == IncidentStatus.REPORTED ? UI.primary("Dispatch units") : UI.subtle("Send more units"),
                    Icons.Kind.TRUCK), this::dispatch));
        }
        if (s == IncidentStatus.DISPATCHED) actions.add(button(UI.primary("Mark on scene"), this::onScene));
        if (s == IncidentStatus.ON_SCENE) actions.add(button(UI.primary("Mark under control"), this::underControl));
        if ((s == IncidentStatus.ON_SCENE || s == IncidentStatus.UNDER_CONTROL) && role.canCloseIncidents()) {
            actions.add(button(UI.withIcon(new RoundButton("Close incident", SUCCESS.darker(), WHITE, null), Icons.Kind.CHECK), this::close));
        }
        if ((s == IncidentStatus.REPORTED || s == IncidentStatus.DISPATCHED) && role.canCancel()) {
            actions.add(button(new RoundButton("Cancel incident", BG, WHITE, DANGER), this::cancel));
        }
        if (!incident.getStation().isBlank()) actions.add(button(UI.subtle("Notify station"), () -> StationNoticeDialog.show(this, app, incident)));
        actions.add(button(UI.withIcon(UI.subtle("Export report (PDF)"), Icons.Kind.DOWNLOAD), this::export));
        actions.add(button(UI.subtle("Back to list"), () -> app.showPage(Portal.INCIDENTS)));
    }

    private static RoundButton button(RoundButton b, Runnable action) {
        b.addActionListener(e -> action.run());
        return b;
    }

    private void renderLeft() {
        leftColumn.removeAll();
        Incident i = incident;

        RoundedPanel call = sectionCard("Call details", Icons.Kind.PHONE);
        JPanel facts = UI.transparent(new GridLayout(0, 2, 18, 14));
        facts.add(fact("Reported", UI.DATE_TIME.format(i.getReportedAt())));
        facts.add(fact("Logged by", i.getReportedBy()));
        facts.add(fact("Caller", i.getCallerName().isBlank() ? "Not given" : i.getCallerName()));
        facts.add(fact("Phone", i.getCallerPhone()));
        facts.add(fact("Address", i.getAddress()));
        facts.add(fact("Area / landmark", join(i.getArea(), i.getLandmark())));
        facts.add(fact("Region", i.getRegion() == null ? "Not set" : i.getRegion().fullName()));
        facts.add(fact("Responding station", i.getStation().isBlank() ? "Not set" : i.getStation()));
        JPanel callBody = UI.transparent(new BorderLayout(0, 16));
        callBody.add(facts, BorderLayout.NORTH);
        callBody.add(block("What the caller reported", i.getDescription()), BorderLayout.CENTER);
        call.add(callBody, BorderLayout.CENTER);
        addLeft(call);

        if (i.hasCoordinates() || !i.getPhotos().isEmpty()) addLeft(locationAndPhotos(i));

        RoundedPanel times = sectionCard("Response times", Icons.Kind.CLOCK);
        JPanel t = UI.transparent(new GridLayout(2, 2, 14, 14));
        t.add(fact("Dispatched", shortTime(i.getDispatchedAt())));
        t.add(fact("First on scene", shortTime(i.getOnSceneAt())));
        t.add(fact("Response time", i.responseMinutes() < 0 ? "-" : i.responseMinutes() + " min"));
        t.add(fact(i.getStatus().isActive() ? "Time since call" : "Total duration", i.elapsedMinutes() + " min"));
        times.add(t, BorderLayout.CENTER);
        addLeft(times);

        if (i.getStatus() == IncidentStatus.CANCELLED) {
            RoundedPanel c = sectionCard("Cancelled", Icons.Kind.ALERT);
            c.add(block("Reason", i.getCancelReason()), BorderLayout.CENTER);
            addLeft(c);
        }
        if (i.getCause() != null) {
            RoundedPanel r = sectionCard("Post-incident report", Icons.Kind.SHIELD);
            JPanel g = UI.transparent(new GridLayout(0, 3, 14, 14));
            g.add(fact("Cause", i.getCause().label()));
            g.add(fact("Injuries", String.valueOf(i.getInjuries())));
            g.add(fact("Fatalities", String.valueOf(i.getFatalities())));
            g.add(fact("Estimated damage", String.format(Locale.ENGLISH, "%,d", i.getDamageEstimate())));
            g.add(fact("Officer in charge", i.getOfficerInCharge()));
            g.add(fact("Closed", time(i.getClosedAt())));
            JPanel rb = UI.transparent(new BorderLayout(0, 16));
            rb.add(g, BorderLayout.NORTH);
            rb.add(block("Final report", i.getFinalReport()), BorderLayout.CENTER);
            r.add(rb, BorderLayout.CENTER);
            addLeft(r);
        }
    }


    /** Map pin position and the attached photos. Click a photo to see it bigger. */
    private RoundedPanel locationAndPhotos(Incident i) {
        RoundedPanel card = sectionCard("Map pin & photos", Icons.Kind.PIN);
        JPanel body = UI.transparent(new BorderLayout(0, 14));
        if (i.hasCoordinates()) {
            String coords = String.format(Locale.ENGLISH, "%.5f, %.5f", i.getLatitude(), i.getLongitude());
            JPanel row = UI.transparent(new BorderLayout(12, 0));
            row.add(fact("Coordinates", coords), BorderLayout.CENTER);
            RoundButton open = UI.withIcon(UI.subtle("Open in map"), Icons.Kind.SEARCH);
            open.addActionListener(e -> {
                String url = String.format(Locale.ROOT, "https://www.openstreetmap.org/?mlat=%.5f&mlon=%.5f#map=17/%.5f/%.5f",
                        i.getLatitude(), i.getLongitude(), i.getLatitude(), i.getLongitude());
                try {
                    java.awt.Desktop.getDesktop().browse(new java.net.URI(url));
                } catch (Exception ex) {
                    UI.info(this, "Open this address in a browser:\n" + url);
                }
            });
            row.add(open, BorderLayout.EAST);
            body.add(row, BorderLayout.NORTH);
        }
        if (!i.getPhotos().isEmpty()) {
            JPanel grid = UI.transparent(new GridLayout(0, 3, 10, 10));
            for (String rel : i.getPhotos()) {
                try {
                    java.awt.image.BufferedImage full = com.fireservice.service.PhotoStore.read(app.incidents().photoPath(rel).toFile());
                    double k = Math.min(1.0, 170.0 / Math.max(full.getWidth(), full.getHeight()));
                    java.awt.image.BufferedImage thumb = com.fireservice.service.PhotoStore.scaled(full,
                            (int) Math.max(1, Math.round(Math.max(full.getWidth(), full.getHeight()) * k)));
                    JLabel pic = new JLabel(new javax.swing.ImageIcon(thumb));
                    pic.setBorder(BorderFactory.createLineBorder(EDGE_SOFT));
                    pic.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
                    pic.setToolTipText("Click to enlarge");
                    pic.addMouseListener(new java.awt.event.MouseAdapter() {
                        @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                            JLabel big = new JLabel(new javax.swing.ImageIcon(com.fireservice.service.PhotoStore.scaled(full, 900)));
                            javax.swing.JScrollPane sp = new javax.swing.JScrollPane(big);
                            sp.setPreferredSize(new Dimension(Math.min(940, big.getPreferredSize().width + 20),
                                    Math.min(640, big.getPreferredSize().height + 20)));
                            JOptionPane.showMessageDialog(IncidentDetailPanel.this, sp, rel, JOptionPane.PLAIN_MESSAGE);
                        }
                    });
                    grid.add(pic);
                } catch (IOException | RuntimeException ex) {
                    grid.add(UI.label("Photo missing", 12, MUTED));
                }
            }
            JPanel wrap = UI.transparent(new BorderLayout());
            wrap.add(grid, BorderLayout.NORTH);
            body.add(wrap, BorderLayout.CENTER);
        }
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private void addLeft(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        leftColumn.add(c);
        leftColumn.add(Box.createVerticalStrut(18));
    }

    private static String join(String a, String b) {
        if (a.isBlank()) return b.isBlank() ? "-" : b;
        return b.isBlank() ? a : a + "  •  " + b;
    }

    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd MMM, HH:mm", Locale.ENGLISH);

    private static String shortTime(LocalDateTime t) {
        return t == null ? "-" : DAY_TIME.format(t);
    }

    private static String time(LocalDateTime t) {
        return t == null ? "-" : UI.DATE_TIME.format(t);
    }

    private static JPanel fact(String caption, String value) {
        JPanel p = UI.transparent(new BorderLayout(0, 4));
        p.add(UI.label(caption.toUpperCase(), 11, MUTED), BorderLayout.NORTH);
        JLabel v = UI.bold(value, 14, WHITE);
        v.setToolTipText(value);
        p.add(v, BorderLayout.CENTER);
        return p;
    }

    /** Multi-line text that wraps to the card width. */
    private static JPanel block(String caption, String text) {
        JPanel p = UI.transparent(new BorderLayout(0, 6));
        p.add(UI.label(caption.toUpperCase(), 11, MUTED), BorderLayout.NORTH);
        JTextArea a = new JTextArea(text);
        a.setEditable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setOpaque(true);
        a.setBackground(PANEL_ALT);
        a.setForeground(WHITE);
        a.setFont(font(Font.PLAIN, 14));
        a.setBorder(new EmptyBorder(10, 12, 10, 12));
        p.add(a, BorderLayout.CENTER);
        return p;
    }

    private void renderUnits() {
        unitsList.removeAll();
        if (incident.getUnitIds().isEmpty()) {
            unitsList.add(UI.label(incident.getStatus().isActive() ? "No units dispatched yet." : "No units attended.", 14, MUTED));
            return;
        }
        boolean canAct = incident.getStatus().isActive() && app.user().getRole().canDispatch();
        for (String id : incident.getUnitIds()) {
            Unit u = app.incidents().unit(id).orElse(null);
            JPanel row = UI.transparent(new BorderLayout(10, 0));
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, EDGE_SOFT), new EmptyBorder(8, 0, 8, 0)));
            if (u == null) {
                row.add(UI.label(id + " (unit removed)", 14, MUTED), BorderLayout.CENTER);
            } else {
                boolean assigned = app.incidents().isAssigned(incident, u);
                JPanel names = UI.transparent(new BorderLayout(0, 1));
                names.add(UI.bold(u.getCallSign(), 14, WHITE), BorderLayout.NORTH);
                names.add(UI.label(u.getType().label() + "  •  " + u.getStation(), 12, MUTED), BorderLayout.CENTER);
                row.add(names, BorderLayout.CENTER);
                JPanel right = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                if (assigned) {
                    right.add(new UI.Pill(u.getStatus().label(), unitColor(u.getStatus())));
                    boolean arrivedPossible = u.getStatus() == UnitStatus.DISPATCHED
                            && (incident.getStatus() == IncidentStatus.ON_SCENE || incident.getStatus() == IncidentStatus.UNDER_CONTROL);
                    if (arrivedPossible) right.add(small("Arrived", () -> run(() -> app.incidents().unitArrived(incident, u, app.user()))));
                    if (canAct) right.add(small("Release", () -> releaseUnit(u)));
                } else {
                    right.add(new UI.Pill("Released", MUTED));
                }
                row.add(right, BorderLayout.EAST);
            }
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            unitsList.add(row);
        }
    }

    private static RoundButton small(String text, Runnable action) {
        RoundButton b = UI.subtle(text);
        b.setFont(font(Font.BOLD, 12));
        b.setBorder(new EmptyBorder(5, 10, 5, 10));
        b.addActionListener(e -> action.run());
        return b;
    }

    private void renderTimeline() {
        timelineList.removeAll();
        List<TimelineEntry> entries = new ArrayList<>(incident.getTimeline());
        java.util.Collections.reverse(entries); // newest first
        for (TimelineEntry e : entries) {
            JPanel row = UI.transparent(new BorderLayout(12, 0));
            row.setBorder(new EmptyBorder(6, 0, 6, 0));
            JLabel when = UI.bold(e.getTime().format(SHORT), 13, ACCENT);
            when.setToolTipText(UI.DATE_TIME.format(e.getTime()));
            when.setVerticalAlignment(JLabel.TOP);
            when.setPreferredSize(new Dimension(44, when.getPreferredSize().height));
            row.add(when, BorderLayout.WEST);
            JPanel text = UI.transparent(new BorderLayout(0, 2));
            text.add(UI.paragraph(e.getText(), 330, 13, WHITE), BorderLayout.CENTER);
            text.add(UI.label(e.getUser() + "  •  " + e.getTime().toLocalDate(), 11, MUTED), BorderLayout.SOUTH);
            row.add(text, BorderLayout.CENTER);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            timelineList.add(row);
        }
    }

    // ----------------------------------------------------------------- actions

    private interface Action {
        void run() throws IOException;
    }

    /** Runs a change, shows any problem to the user, then refreshes the screen. */
    private void run(Action action) {
        try {
            action.run();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            UI.error(this, ex.getMessage());
        } catch (IOException ex) {
            UI.error(this, "Could not save the change: " + ex.getMessage());
        }
        render();
        app.refreshBadges();
    }

    private void addNote() {
        String text = note.getText().trim();
        if (text.isEmpty()) return;
        run(() -> {
            app.incidents().addNote(incident, text, app.user());
            note.setText("");
        });
    }

    private void dispatch() {
        List<Unit> free = app.incidents().availableUnits();
        if (free.isEmpty()) {
            UI.info(this, "No units are available right now. Release a unit from another incident, or check the Units page.");
            return;
        }
        List<String> suggested = app.incidents().recommendedUnits(incident.getType(), incident.isPeopleTrapped(), incident.getStation());
        JPanel list = UI.transparent(new GridLayout(0, 1, 0, 6));
        List<JCheckBox> boxes = new ArrayList<>();
        for (Unit u : free) {
            JCheckBox b = new JCheckBox(u.describe());
            b.setOpaque(false);
            b.setForeground(WHITE);
            b.setFont(font(Font.PLAIN, 14));
            b.setFocusPainted(false);
            b.setSelected(incident.getUnitIds().isEmpty() && suggested.contains(u.getId()));
            b.putClientProperty("unit", u.getId());
            boxes.add(b);
            list.add(b);
        }
        JPanel form = UI.transparent(new BorderLayout(0, 12));
        form.add(UI.label("Choose the units to send to " + incident.getId() + ":", 14, WHITE), BorderLayout.NORTH);
        form.add(list, BorderLayout.CENTER);
        int r = JOptionPane.showConfirmDialog(this, form, "Dispatch units", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, Icons.of(Icons.Kind.TRUCK, 40, ACCENT));
        if (r != JOptionPane.OK_OPTION) return;
        List<String> ids = new ArrayList<>();
        for (JCheckBox b : boxes) if (b.isSelected()) ids.add((String) b.getClientProperty("unit"));
        run(() -> app.incidents().dispatch(incident, ids, app.user()));
    }

    private void onScene() {
        run(() -> app.incidents().markOnScene(incident, app.user()));
    }

    private void underControl() {
        run(() -> app.incidents().markUnderControl(incident, app.user()));
    }

    private void releaseUnit(Unit u) {
        int r = JOptionPane.showConfirmDialog(this, "Release " + u.getCallSign() + " and send it back to " + u.getStation() + "?",
                "Release unit", JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) run(() -> app.incidents().releaseUnit(incident, u, app.user()));
    }

    private void close() {
        JComboBox<Cause> cause = UI.combo(Cause.values());
        cause.setSelectedItem(Cause.UNDETERMINED);
        JTextField injuries = UI.textField(4);
        JTextField fatalities = UI.textField(4);
        JTextField damage = UI.textField(12);
        JTextField officer = UI.textField(80);
        JTextArea report = UI.textArea(4, 3000);
        injuries.setText("0");
        fatalities.setText("0");
        damage.setText("0");
        officer.setText(app.user().getFullName());

        JPanel numbers = UI.transparent(new GridLayout(1, 3, 12, 0));
        numbers.add(UI.field("Injuries", injuries));
        numbers.add(UI.field("Fatalities", fatalities));
        numbers.add(UI.field("Estimated damage", damage));
        JPanel form = UI.transparent(new GridLayout(0, 1, 0, 12));
        form.add(UI.field("Cause of the incident", cause));
        form.add(numbers);
        form.add(UI.field("Officer in charge", officer));
        JPanel all = UI.transparent(new BorderLayout(0, 12));
        all.add(form, BorderLayout.NORTH);
        all.add(UI.field("Final report: what was done, outcome, hand-over", UI.areaScroll(report)), BorderLayout.CENTER);
        all.setPreferredSize(new Dimension(520, 400));

        while (true) {
            int r = JOptionPane.showConfirmDialog(this, all, "Close " + incident.getId() + " - post-incident report",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE, Icons.of(Icons.Kind.SHIELD, 40, SUCCESS));
            if (r != JOptionPane.OK_OPTION) return;
            try {
                int inj = parseInt(injuries.getText(), "Injuries");
                int fat = parseInt(fatalities.getText(), "Fatalities");
                long dmg = parseLong(damage.getText().replace(",", ""), "Estimated damage");
                app.incidents().close(incident, (Cause) cause.getSelectedItem(), inj, fat, dmg,
                        officer.getText(), report.getText(), app.user());
                render();
                app.refreshBadges();
                UI.info(this, incident.getId() + " is closed and all its units are available again.");
                return;
            } catch (IllegalArgumentException | IllegalStateException ex) {
                UI.error(this, ex.getMessage()); // keep what was typed and show the form again
            } catch (IOException ex) {
                UI.error(this, "Could not save: " + ex.getMessage());
                return;
            }
        }
    }

    private static int parseInt(String s, String field) {
        try {
            int v = Integer.parseInt(s.trim());
            if (v < 0) throw new NumberFormatException();
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a whole number (0 or more).");
        }
    }

    private static long parseLong(String s, String field) {
        try {
            long v = Long.parseLong(s.trim());
            if (v < 0) throw new NumberFormatException();
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a whole number (0 or more), without currency signs.");
        }
    }

    private void cancel() {
        JTextArea reason = UI.textArea(3, 500);
        JPanel form = UI.transparent(new BorderLayout(0, 10));
        form.add(UI.paragraph("Cancel " + incident.getId() + "? Use this for hoax calls, duplicates, or emergencies "
                + "resolved before any unit arrived. Assigned units will be released.", 420, 14, WHITE), BorderLayout.NORTH);
        form.add(UI.field("Reason", UI.areaScroll(reason)), BorderLayout.CENTER);
        form.setPreferredSize(new Dimension(440, 200));
        int r = JOptionPane.showConfirmDialog(this, form, "Cancel incident", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (r == JOptionPane.OK_OPTION) run(() -> app.incidents().cancel(incident, reason.getText(), app.user()));
    }

    private void export() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save incident report");
        FileNameExtensionFilter pdf = new FileNameExtensionFilter("PDF document (*.pdf)", "pdf");
        FileNameExtensionFilter html = new FileNameExtensionFilter("Web page (*.html) - open in a browser to print", "html");
        chooser.addChoosableFileFilter(html);
        chooser.addChoosableFileFilter(pdf);
        chooser.setFileFilter(pdf);
        chooser.setSelectedFile(new File(incident.getId() + "-report.pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = chooser.getSelectedFile();
        String lower = f.getName().toLowerCase(Locale.ROOT);
        boolean asHtml = lower.endsWith(".html") || (!lower.endsWith(".pdf") && chooser.getFileFilter() == html);
        if (!lower.endsWith(".pdf") && !lower.endsWith(".html")) {
            f = new File(f.getParentFile(), f.getName() + (asHtml ? ".html" : ".pdf"));
        }
        try {
            if (asHtml) Exporter.exportReport(incident, app.incidents().units(), f.toPath(), rel -> app.incidents().photoPath(rel));
            else Exporter.exportPdf(incident, app.incidents().units(), f.toPath(), rel -> app.incidents().photoPath(rel));
            int open = JOptionPane.showConfirmDialog(this, "Report saved to:\n" + f.getAbsolutePath() + "\n\nOpen it now?",
                    "Report saved", JOptionPane.YES_NO_OPTION);
            if (open == JOptionPane.YES_OPTION && java.awt.Desktop.isDesktopSupported()) {
                if (asHtml) java.awt.Desktop.getDesktop().browse(f.toURI());
                else java.awt.Desktop.getDesktop().open(f);
            }
        } catch (IOException | UnsupportedOperationException ex) {
            UI.error(this, "Could not save or open the report: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------ steps

    /** Reported → Dispatched → On Scene → Under Control → Closed, with the time each step happened. */
    private static class Steps extends JComponent {
        private Incident incident;

        Steps() {
            setPreferredSize(new Dimension(700, 86));
        }

        void setIncident(Incident incident) {
            this.incident = incident;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (incident == null) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            boolean cancelled = incident.getStatus() == IncidentStatus.CANCELLED;
            String[] labels = {"Reported", "Dispatched", "On Scene", "Under Control", cancelled ? "Cancelled" : "Closed"};
            LocalDateTime[] times = {incident.getReportedAt(), incident.getDispatchedAt(), incident.getOnSceneAt(),
                    incident.getControlledAt(), incident.getClosedAt()};
            int n = labels.length, r = 14, cy = 20, margin = 60;
            float step = (getWidth() - 2f * margin) / (n - 1);

            for (int i = 0; i < n - 1; i++) {
                boolean done = times[i + 1] != null;
                g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(done ? ACCENT : EDGE_SOFT);
                g2.drawLine(Math.round(margin + i * step) + r, cy, Math.round(margin + (i + 1) * step) - r, cy);
            }
            FontMetrics fmBold = g2.getFontMetrics(font(Font.BOLD, 13));
            FontMetrics fmSmall = g2.getFontMetrics(font(Font.PLAIN, 12));
            for (int i = 0; i < n; i++) {
                int cx = Math.round(margin + i * step);
                boolean done = times[i] != null;
                Color c = (i == n - 1 && cancelled) ? MUTED : (i == n - 1 ? SUCCESS : ACCENT);
                if (done) {
                    g2.setColor(c);
                    g2.fillOval(cx - r, cy - r, 2 * r, 2 * r);
                    g2.setColor(BG);
                    g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    if (i == n - 1 && cancelled) {
                        g2.drawLine(cx - 5, cy - 5, cx + 5, cy + 5);
                        g2.drawLine(cx + 5, cy - 5, cx - 5, cy + 5);
                    } else {
                        g2.drawPolyline(new int[]{cx - 6, cx - 1, cx + 7}, new int[]{cy, cy + 5, cy - 5}, 3);
                    }
                } else {
                    g2.setColor(PANEL);
                    g2.fillOval(cx - r, cy - r, 2 * r, 2 * r);
                    g2.setColor(EDGE);
                    g2.setStroke(new BasicStroke(2f));
                    g2.drawOval(cx - r, cy - r, 2 * r, 2 * r);
                }
                g2.setFont(font(Font.BOLD, 13));
                g2.setColor(done ? WHITE : MUTED);
                g2.drawString(labels[i], cx - fmBold.stringWidth(labels[i]) / 2, cy + r + 20);
                if (done) {
                    String t = times[i].format(SHORT);
                    g2.setFont(font(Font.PLAIN, 12));
                    g2.setColor(MUTED);
                    g2.drawString(t, cx - fmSmall.stringWidth(t) / 2, cy + r + 38);
                }
            }
            g2.dispose();
        }
    }
}
