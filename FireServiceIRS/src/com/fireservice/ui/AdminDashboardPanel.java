package com.fireservice.ui;

import com.fireservice.model.Incident;
import com.fireservice.model.Role;
import com.fireservice.model.Unit;
import com.fireservice.model.UnitStatus;
import com.fireservice.model.User;
import com.fireservice.service.Statistics;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.fireservice.ui.Theme.*;

/** Administrator dashboard: the state of the whole system (people, fleet, incidents), not the live operation. */
class AdminDashboardPanel extends JPanel implements Page {
    private final Portal app;
    private final JLabel staffValue = UI.bold("0", 26, WHITE);
    private final JLabel fleetValue = UI.bold("0", 26, WHITE);
    private final JLabel monthValue = UI.bold("0", 26, WHITE);
    private final JLabel responseValue = UI.bold("-", 26, WHITE);
    private final JPanel recentList = UI.transparent(null);
    private final JPanel staffList = UI.transparent(null);
    private final JPanel fleetList = UI.transparent(null);
    private final JPanel attentionList = UI.transparent(null);

    AdminDashboardPanel(Portal app) {
        super(new BorderLayout(0, 20));
        this.app = app;
        setBackground(BG);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        JPanel tiles = UI.transparent(new GridLayout(1, 4, 16, 0));
        tiles.add(tile("Active staff accounts", staffValue, Icons.Kind.USERS, BLUE));
        tiles.add(tile("Fleet in service", fleetValue, Icons.Kind.TRUCK, SUCCESS));
        tiles.add(tile("Incidents, 30 days", monthValue, Icons.Kind.FLAME, DANGER));
        tiles.add(tile("Avg response, 30 days", responseValue, Icons.Kind.CLOCK, ACCENT));

        for (JPanel p : new JPanel[]{recentList, staffList, fleetList, attentionList}) p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        RoundButton users = UI.withIcon(UI.subtle("Manage users"), Icons.Kind.USERS);
        users.addActionListener(e -> app.showPage(Portal.USERS));
        RoundButton fleet = UI.withIcon(UI.subtle("Manage fleet"), Icons.Kind.TRUCK);
        fleet.addActionListener(e -> app.showPage(Portal.UNITS));
        JPanel actions = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(users);
        actions.add(fleet);

        RoundedPanel recent = card("Recent incidents", "Newest first. Click to open.", actions);
        recent.add(recentList, BorderLayout.CENTER);

        RoundedPanel attention = card("Needs attention", "Accounts and units that need an administrator.", null);
        attention.add(attentionList, BorderLayout.CENTER);
        RoundedPanel staff = card("Staff by role", "Active accounts.", null);
        staff.add(staffList, BorderLayout.CENTER);
        RoundedPanel fleetCard = card("Fleet by status", "All units across stations.", null);
        fleetCard.add(fleetList, BorderLayout.CENTER);

        JPanel side = UI.transparent(new GridLayout(3, 1, 0, 16));
        side.add(attention);
        side.add(staff);
        side.add(fleetCard);
        side.setPreferredSize(new Dimension(360, 10));

        JPanel center = UI.transparent(new BorderLayout(20, 0));
        center.add(recent, BorderLayout.CENTER);
        center.add(side, BorderLayout.EAST);

        add(tiles, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
    }

    @Override
    public void onShow() {
        List<User> users = app.auth().allUsers();
        List<Unit> units = app.incidents().units();
        List<Incident> all = new ArrayList<>(app.incidents().all());
        all.sort(Comparator.comparing(Incident::getReportedAt).reversed());
        Statistics month = new Statistics(all, LocalDateTime.now().minusDays(30), 1);

        int activeUsers = 0;
        for (User u : users) if (u.isActive()) activeUsers++;
        int inService = 0;
        for (Unit u : units) if (u.getStatus() != UnitStatus.OUT_OF_SERVICE) inService++;
        staffValue.setText(activeUsers + " / " + users.size());
        fleetValue.setText(inService + " / " + units.size());
        monthValue.setText(String.valueOf(month.total));
        responseValue.setText(Statistics.formatMinutes(month.averageResponseMinutes));

        recentList.removeAll();
        if (all.isEmpty()) addRow(recentList, UI.label("No incidents have been logged yet.", 15, MUTED), 0);
        for (int n = 0; n < Math.min(8, all.size()); n++) addRow(recentList, incidentRow(all.get(n)), 8);

        staffList.removeAll();
        for (Role r : Role.values()) {
            int n = 0;
            for (User u : users) if (u.isActive() && u.getRole() == r) n++;
            addRow(staffList, statRow(r.label(), String.valueOf(n), WHITE), 4);
        }

        fleetList.removeAll();
        for (UnitStatus s : UnitStatus.values()) {
            int n = 0;
            for (Unit u : units) if (u.getStatus() == s) n++;
            addRow(fleetList, statRow(s.label(), String.valueOf(n), unitColor(s)), 4);
        }

        attentionList.removeAll();
        int disabled = 0, pending = 0, out = 0;
        for (User u : users) {
            if (!u.isActive()) disabled++;
            else if (u.isMustChangePassword()) pending++;
        }
        for (Unit u : units) if (u.getStatus() == UnitStatus.OUT_OF_SERVICE) out++;
        if (disabled + pending + out == 0) {
            addRow(attentionList, UI.label("Nothing needs attention.", 14, MUTED), 0);
        } else {
            if (pending > 0) addRow(attentionList, statRow("Waiting for first sign-in", String.valueOf(pending), AMBER), 4);
            if (disabled > 0) addRow(attentionList, statRow("Disabled accounts", String.valueOf(disabled), MUTED), 4);
            if (out > 0) addRow(attentionList, statRow("Units out of service", String.valueOf(out), DANGER), 4);
        }

        revalidate();
        repaint();
    }

    private static JComponent statRow(String name, String value, Color color) {
        JPanel row = UI.transparent(new BorderLayout(10, 0));
        row.setBorder(new EmptyBorder(3, 2, 3, 2));
        row.add(UI.label(name, 14, MUTED), BorderLayout.WEST);
        JLabel v = UI.bold(value, 15, color);
        v.setHorizontalAlignment(JLabel.RIGHT);
        row.add(v, BorderLayout.EAST);
        return row;
    }

    private JComponent incidentRow(Incident i) {
        Color sev = severityColor(i.getSeverity());
        RoundedPanel row = new RoundedPanel(new BorderLayout(14, 0), 14, PANEL_ALT, EDGE_SOFT, 14);
        row.setBorder(new EmptyBorder(12, 18, 12, 16));

        JPanel title = UI.transparent(new FlowLayout(FlowLayout.LEFT, 10, 0));
        title.add(UI.bold(i.getId(), 15, WHITE));
        title.add(UI.label(i.getType().label(), 15, WHITE));
        title.add(new UI.Pill(i.getSeverity().label(), sev));
        title.add(new UI.Pill(i.getStatus().label(), statusColor(i.getStatus())));
        JLabel when = UI.label(i.getReportedAt().format(UI.DATE_TIME), 13, MUTED);
        JLabel where = UI.label(i.fullLocation(), 13, MUTED);
        where.setIcon(Icons.of(Icons.Kind.PIN, 14, MUTED));
        where.setBorder(new EmptyBorder(6, 10, 0, 0));

        JPanel text = UI.transparent(new BorderLayout());
        text.add(title, BorderLayout.NORTH);
        text.add(where, BorderLayout.CENTER);
        row.add(text, BorderLayout.CENTER);
        row.add(when, BorderLayout.EAST);

        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { app.openIncident(i.getId()); }
            @Override public void mouseEntered(MouseEvent e) { row.setOutline(ACCENT); }
            @Override public void mouseExited(MouseEvent e) { row.setOutline(EDGE_SOFT); }
        });
        return row;
    }

    private static void addRow(JPanel list, JComponent row, int gap) {
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        list.add(row);
        if (gap > 0) list.add(Box.createVerticalStrut(gap));
    }

    private static JPanel tile(String caption, JLabel value, Icons.Kind kind, Color color) {
        RoundedPanel t = new RoundedPanel(new BorderLayout(12, 0), 15, PANEL, EDGE_SOFT, 16);
        JLabel icon = new JLabel(Icons.of(kind, 26, color)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 36));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        icon.setPreferredSize(new Dimension(48, 48));
        icon.setHorizontalAlignment(JLabel.CENTER);
        t.add(icon, BorderLayout.WEST);
        JPanel text = UI.transparent(new BorderLayout(0, 2));
        text.add(UI.label(caption.toUpperCase(), 11, MUTED), BorderLayout.NORTH);
        text.add(value, BorderLayout.CENTER);
        t.add(text, BorderLayout.CENTER);
        return t;
    }

    private static RoundedPanel card(String title, String subtitle, JComponent action) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14), 20, PANEL, EDGE_SOFT, 16);
        JPanel head = UI.transparent(new BorderLayout());
        JPanel titles = UI.transparent(new BorderLayout(0, 3));
        titles.add(UI.bold(title, 18, WHITE), BorderLayout.NORTH);
        titles.add(UI.label(subtitle, 13, MUTED), BorderLayout.CENTER);
        head.add(titles, BorderLayout.WEST);
        if (action != null) head.add(action, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);
        return card;
    }
}
