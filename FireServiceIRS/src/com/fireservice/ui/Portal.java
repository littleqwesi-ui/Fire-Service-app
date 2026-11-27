package com.fireservice.ui;

import com.fireservice.model.Incident;
import com.fireservice.model.IncidentStatus;
import com.fireservice.model.Severity;
import com.fireservice.model.User;
import com.fireservice.service.AuthService;
import com.fireservice.service.IncidentService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static com.fireservice.ui.Theme.*;

/**
 * The signed-in workspace: sidebar + top bar + the current page.
 * This is the shared shell. {@link AdminPortal} and {@link StaffPortal} each decide
 * which pages and menu entries exist, so the two kinds of user never share a screen.
 */
abstract class Portal extends JPanel {
    static final String DASHBOARD = "Dashboard";
    static final String NEW_INCIDENT = "New Incident";
    static final String INCIDENTS = "Incidents";
    static final String DETAIL = "Incident Details";
    static final String UNITS = "Units & Stations";
    static final String STATISTICS = "Statistics";
    static final String USERS = "User Management";
    static final String ACCOUNT = "My Account";

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("EEE dd MMM yyyy   HH:mm:ss", Locale.ENGLISH);

    private final AppFrame frame;

    private final CardLayout pageCards = new CardLayout();
    private final JPanel pages = new JPanel(pageCards);
    private final Map<String, JComponent> pageMap = new LinkedHashMap<>();
    private final Map<String, NavButton> nav = new LinkedHashMap<>();

    private final JLabel pageTitle = UI.bold("", 24, WHITE);
    private final JLabel clock = UI.label("", 14, MUTED);
    private final UI.Pill activeChip = new UI.Pill();
    private final JLabel userName = UI.bold("", 14, WHITE);
    private final JLabel userRole = UI.label("", 12, MUTED);
    private final Timer clockTimer;
    private final Timer refreshTimer;

    private IncidentDetailPanel detailPanel;
    private String currentPage;

    // ---- alerts for High / Critical incidents
    private final AlertBanner alertBanner = new AlertBanner();
    private final Set<String> alerted = new HashSet<>();
    private final Consumer<Incident> alertListener = inc ->
            javax.swing.SwingUtilities.invokeLater(() -> raiseAlert(inc, false));

    Portal(AppFrame frame) {
        super(new BorderLayout());
        this.frame = frame;
        setBackground(BG);

        add(buildSidebar(), BorderLayout.WEST);
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(BG);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(alertBanner, BorderLayout.NORTH);
        top.add(buildTopBar(), BorderLayout.CENTER);
        right.add(top, BorderLayout.NORTH);
        right.add(pages, BorderLayout.CENTER);
        add(right, BorderLayout.CENTER);
        pages.setBackground(BG);

        clock.setText(LocalDateTime.now().format(CLOCK));
        clockTimer = new Timer(1000, e -> clock.setText(LocalDateTime.now().format(CLOCK)));
        refreshTimer = new Timer(30_000, e -> {
            refreshBadges();
            checkUndispatched();
            if (DASHBOARD.equals(currentPage)) ((Page) pageMap.get(DASHBOARD)).onShow();
        });
    }

    // ------------------------------------------------- what each portal supplies

    /** Small line under the brand name, e.g. "Administration". */
    protected abstract String portalName();

    /** Adds this portal's pages with {@link #addPage}. */
    protected abstract void buildPages();

    /** Adds this portal's sidebar entries with {@link #addNav}. */
    protected abstract void buildNav(JPanel menu);

    /** Subclasses call this once, at the end of their constructor. */
    protected final void init() {
        // the sidebar was built in the super constructor, before the subclass could answer;
        // build the portal-specific parts now
        buildNav(menuPanel);
        menuPanel.add(Box.createVerticalGlue());
        buildPages();
        brandSub.setText(portalName());
    }

    protected final void addPage(String name, JComponent page) {
        pageMap.put(name, page);
        pages.add(UI.scroll(new PageWrapper(page), BG), name);
    }

    /** Creates the incident detail page (needed by both portals) and registers it. */
    protected final void addDetailPage() {
        detailPanel = new IncidentDetailPanel(this);
        addPage(DETAIL, detailPanel);
    }

    // ------------------------------------------------------------------ shell

    private final JPanel menuPanel = UI.transparent(null);
    private RoundButton logout;
    private final JLabel brandSub = UI.label("", 13, ACCENT);

    private JPanel buildSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(SIDEBAR);
        side.setPreferredSize(new Dimension(250, 10));
        side.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, EDGE_SOFT));

        JPanel brand = UI.transparent(new BorderLayout(12, 0));
        brand.setBorder(new EmptyBorder(22, 20, 22, 16));
        brand.add(new JLabel(Icons.logo(46)), BorderLayout.WEST);
        JPanel names = UI.transparent(new GridLayout(2, 1));
        names.add(UI.bold("FIRE SERVICE", 17, WHITE));
        names.add(brandSub);
        brand.add(names, BorderLayout.CENTER);

        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setBorder(new EmptyBorder(6, 12, 6, 12));

        JPanel userBox = UI.transparent(new BorderLayout(10, 10));
        userBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, EDGE_SOFT), new EmptyBorder(16, 20, 18, 16)));
        JPanel who = UI.transparent(new GridLayout(2, 1, 0, 2));
        who.add(userName);
        who.add(userRole);
        userBox.add(new JLabel(Icons.of(Icons.Kind.USER, 30, MUTED)), BorderLayout.WEST);
        userBox.add(who, BorderLayout.CENTER);
        logout = UI.withIcon(new RoundButton("Log out", SIDEBAR, WHITE, EDGE), Icons.Kind.LOGOUT);
        logout.setBorder(new EmptyBorder(8, 14, 8, 14));
        logout.addActionListener(e -> frame.logout());
        userBox.add(logout, BorderLayout.SOUTH);

        side.add(brand, BorderLayout.NORTH);
        side.add(menuPanel, BorderLayout.CENTER);
        side.add(userBox, BorderLayout.SOUTH);
        return side;
    }

    protected final void addNav(JPanel menu, String page, Icons.Kind icon) {
        NavButton b = new NavButton(page, icon);
        b.addActionListener(e -> showPage(page));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        nav.put(page, b);
        menu.add(b);
        menu.add(Box.createVerticalStrut(4));
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, EDGE_SOFT), new EmptyBorder(16, 30, 16, 30)));
        bar.add(pageTitle, BorderLayout.WEST);

        JPanel right = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        activeChip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        activeChip.setToolTipText("Show the dashboard");
        activeChip.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { showPage(DASHBOARD); }
        });
        right.add(activeChip);
        right.add(new JLabel(Icons.of(Icons.Kind.CLOCK, 18, MUTED)));
        right.add(clock);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // ------------------------------------------------------------- navigation

    /** Called by AppFrame right after sign-in. */
    final void start() {
        updateUserBox();
        incidents().addAlertListener(alertListener);
        clockTimer.start();
        refreshTimer.start();
        showPage(DASHBOARD);
    }

    /** Called by AppFrame on sign-out. */
    final void stop() {
        incidents().removeAlertListener(alertListener);
        alertBanner.dismiss();
        clockTimer.stop();
        refreshTimer.stop();
    }

    public void showPage(String name) {
        if (!pageMap.containsKey(name)) name = DASHBOARD;
        currentPage = name;
        pageCards.show(pages, name);
        pageTitle.setText(name);
        nav.forEach((page, button) -> button.setActive(page.equals(currentPage)
                || (DETAIL.equals(currentPage) && INCIDENTS.equals(page))));
        JComponent page = pageMap.get(name);
        if (page instanceof Page) ((Page) page).onShow();
        refreshBadges();
    }

    public void openIncident(String id) {
        detailPanel.setIncident(id);
        showPage(DETAIL);
    }

    public void refreshBadges() {
        int active = incidents().active().size();
        activeChip.set(active == 0 ? "No active incidents" : active + " active incident" + (active == 1 ? "" : "s"),
                active == 0 ? SUCCESS : DANGER);
    }

    public void updateUserBox() {
        User u = user();
        logout.setText(frame.isGuest() ? "Exit to start screen" : "Log out");
        userName.setText(u.getFullName());
        userRole.setText(frame.isGuest() ? "Staff access" : u.getRole().label() + "  \u2022  " + u.getUsername());
    }

    // ----------------------------------------------------------------- alerts

    /** Shows the red alert banner and beeps for a High or Critical incident. */
    private void raiseAlert(Incident inc, boolean overdue) {
        if (overdue ? !alerted.add(inc.getId() + "/overdue") : !alerted.add(inc.getId())) return;
        String sev = inc.getSeverity().label().toUpperCase();
        String text = overdue
                ? sev + " incident " + inc.getId() + " is still NOT DISPATCHED: " + inc.getType().label() + " at " + inc.fullLocation()
                : sev + " INCIDENT " + inc.getId() + ": " + inc.getType().label() + " at " + inc.fullLocation()
                + (inc.isPeopleTrapped() ? "  -  PEOPLE TRAPPED" : "");
        alertBanner.show(text, inc.getId());
    }

    /** A serious call that was logged but still has no units after 2 minutes gets flagged again. */
    private void checkUndispatched() {
        LocalDateTime now = LocalDateTime.now();
        for (Incident i : incidents().active()) {
            if (i.getStatus() == IncidentStatus.REPORTED && i.getSeverity().compareTo(Severity.HIGH) >= 0
                    && i.getReportedAt().isBefore(now.minusMinutes(2)) && i.getReportedAt().isAfter(now.minusHours(1))) {
                raiseAlert(i, true);
            }
        }
    }

    /** Red strip across the top of the window. It flashes and beeps for a short while, then stays until dismissed. */
    private final class AlertBanner extends JPanel {
        private final JLabel text = UI.bold("", 15, WHITE);
        private final Timer flash;
        private String incidentId;
        private int ticks;
        private boolean bright;

        AlertBanner() {
            super(new BorderLayout(14, 0));
            setBorder(new EmptyBorder(10, 30, 10, 30));
            setBackground(new Color(150, 22, 22));
            setVisible(false);
            JLabel icon = new JLabel(Icons.of(Icons.Kind.ALERT, 26, WHITE));
            add(icon, BorderLayout.WEST);
            add(text, BorderLayout.CENTER);
            RoundButton view = UI.subtle("View");
            view.addActionListener(e -> {
                String id = incidentId;
                dismiss();
                if (id != null) openIncident(id);
            });
            RoundButton ok = UI.subtle("Dismiss");
            ok.addActionListener(e -> dismiss());
            JPanel buttons = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            buttons.add(view);
            buttons.add(ok);
            add(buttons, BorderLayout.EAST);
            flash = new Timer(600, e -> {
                bright = !bright;
                setBackground(bright ? new Color(214, 48, 49) : new Color(150, 22, 22));
                if (++ticks <= 6) java.awt.Toolkit.getDefaultToolkit().beep();
                if (ticks >= 40) {   // stop flashing after about 24 seconds, keep the banner
                    ((Timer) e.getSource()).stop();
                    setBackground(new Color(190, 32, 32));
                }
            });
        }

        void show(String message, String id) {
            incidentId = id;
            text.setText(message);
            ticks = 0;
            setVisible(true);
            flash.restart();
            revalidate();
        }

        void dismiss() {
            flash.stop();
            setVisible(false);
            incidentId = null;
            revalidate();
        }
    }

    public User user() { return frame.user(); }
    public boolean isGuest() { return frame.isGuest(); }
    public IncidentService incidents() { return frame.incidents(); }
    public AuthService auth() { return frame.auth(); }
    public String currentPage() { return currentPage; }

    // ------------------------------------------------------------------ nav

    /** Sidebar entry: icon + label, highlighted with a red bar when active. */
    private static class NavButton extends JButton {
        private final Icons.Kind kind;
        private boolean active;

        NavButton(String text, Icons.Kind kind) {
            super(text);
            this.kind = kind;
            setFont(font(Font.BOLD, 14));
            setHorizontalAlignment(LEFT);
            setIconTextGap(14);
            setBorder(new EmptyBorder(11, 16, 11, 12));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            setActive(false);
        }

        void setActive(boolean active) {
            this.active = active;
            Color c = active ? WHITE : MUTED;
            setForeground(c);
            setIcon(Icons.of(kind, 20, active ? ACCENT : MUTED));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active || getModel().isRollover()) {
                g2.setColor(active ? PANEL_ALT : PANEL);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            }
            if (active) {
                g2.setColor(PRIMARY);
                g2.fillRoundRect(0, 8, 4, getHeight() - 16, 4, 4);
            }
            if (isFocusOwner()) {
                g2.setColor(ACCENT);
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
