package com.fireservice.ui;

import com.fireservice.model.Incident;
import com.fireservice.model.IncidentStatus;
import com.fireservice.model.Unit;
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
import java.util.List;

import static com.fireservice.ui.Theme.*;

/** Staff (dispatcher / officer) dashboard: what is happening now and which units are free. */
class StaffDashboardPanel extends JPanel implements Page {
    private final Portal app;
    private final JLabel activeValue = UI.bold("0", 26, WHITE);
    private final JLabel waitingValue = UI.bold("0", 26, WHITE);
    private final JLabel unitsValue = UI.bold("0", 26, WHITE);
    private final JLabel responseValue = UI.bold("-", 26, WHITE);
    private final JPanel incidentList = UI.transparent(null);
    private final JPanel unitList = UI.transparent(null);
    private final RoundButton newIncident;

    StaffDashboardPanel(Portal app) {
        super(new BorderLayout(0, 20));
        this.app = app;
        setBackground(BG);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        JPanel tiles = UI.transparent(new GridLayout(1, 4, 16, 0));
        tiles.add(tile("Active incidents", activeValue, Icons.Kind.FLAME, DANGER));
        tiles.add(tile("Awaiting dispatch", waitingValue, Icons.Kind.ALERT, ACCENT));
        tiles.add(tile("Units available", unitsValue, Icons.Kind.TRUCK, SUCCESS));
        tiles.add(tile("Avg response", responseValue, Icons.Kind.CLOCK, BLUE));

        newIncident = UI.withIcon(UI.primary("New Incident"), Icons.Kind.PLUS);
        newIncident.addActionListener(e -> app.showPage(Portal.NEW_INCIDENT));

        incidentList.setLayout(new BoxLayout(incidentList, BoxLayout.Y_AXIS));
        unitList.setLayout(new BoxLayout(unitList, BoxLayout.Y_AXIS));

        RoundedPanel incidentsCard = card("Active incidents", "Most serious first. Click one to manage it.", newIncident);
        incidentsCard.add(incidentList, BorderLayout.CENTER);

        RoundedPanel unitsCard = card("Unit status board", "Where every unit is right now.", null);
        unitsCard.add(unitList, BorderLayout.CENTER);
        unitsCard.setPreferredSize(new Dimension(340, 10));

        JPanel center = UI.transparent(new BorderLayout(20, 0));
        center.add(incidentsCard, BorderLayout.CENTER);
        center.add(unitsCard, BorderLayout.EAST);

        add(tiles, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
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
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 16), 20, PANEL, EDGE_SOFT, 16);
        JPanel head = UI.transparent(new BorderLayout());
        JPanel titles = UI.transparent(new BorderLayout(0, 3));
        titles.add(UI.bold(title, 18, WHITE), BorderLayout.NORTH);
        titles.add(UI.label(subtitle, 13, MUTED), BorderLayout.CENTER);
        head.add(titles, BorderLayout.WEST);
        if (action != null) {
            JPanel holder = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            holder.add(action);
            head.add(holder, BorderLayout.EAST);
        }
        card.add(head, BorderLayout.NORTH);
        return card;
    }

    @Override
    public void onShow() {
        newIncident.setVisible(app.user() != null && app.user().getRole().canLogIncidents());
        List<Incident> active = app.incidents().active();
        int waiting = 0;
        for (Incident i : active) if (i.getStatus() == IncidentStatus.REPORTED) waiting++;
        List<Unit> units = app.incidents().units();
        int free = 0;
        for (Unit u : units) if (u.isAvailable()) free++;
        Statistics month = new Statistics(app.incidents().all(), LocalDateTime.now().minusDays(30), 1);

        activeValue.setText(String.valueOf(active.size()));
        activeValue.setForeground(active.isEmpty() ? WHITE : DANGER);
        waitingValue.setText(String.valueOf(waiting));
        waitingValue.setForeground(waiting == 0 ? WHITE : ACCENT);
        unitsValue.setText(free + " / " + units.size());
        responseValue.setText(Statistics.formatMinutes(month.averageResponseMinutes));

        incidentList.removeAll();
        if (active.isEmpty()) {
            JPanel empty = UI.transparent(new BorderLayout(14, 0));
            empty.setBorder(new EmptyBorder(30, 10, 30, 10));
            empty.add(new JLabel(Icons.of(Icons.Kind.CHECK, 34, SUCCESS)), BorderLayout.WEST);
            empty.add(UI.label("No active incidents. All units are standing by.", 16, MUTED), BorderLayout.CENTER);
            addRow(incidentList, empty, 0);
        } else {
            for (Incident i : active) addRow(incidentList, incidentRow(i), 10);
        }

        unitList.removeAll();
        for (Unit u : units) addRow(unitList, unitRow(u), 6);

        revalidate();
        repaint();
    }

    private static void addRow(JPanel list, JComponent row, int gap) {
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        list.add(row);
        if (gap > 0) list.add(Box.createVerticalStrut(gap));
    }

    private JComponent incidentRow(Incident i) {
        Color sev = severityColor(i.getSeverity());
        RoundedPanel row = new RoundedPanel(new BorderLayout(14, 0), 14, PANEL_ALT, EDGE_SOFT, 14) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(sev);
                g2.fillRoundRect(0, 0, 6, getHeight(), 6, 6);
                g2.dispose();
            }
        };
        row.setBorder(new EmptyBorder(14, 22, 14, 16));

        // Three short lines so the row reads well at any window width:
        // number + type (and time on the right) / location / badges.
        JPanel line1 = UI.transparent(new BorderLayout(10, 0));
        JPanel title = UI.transparent(new FlowLayout(FlowLayout.LEFT, 10, 0));
        title.add(UI.bold(i.getId(), 15, WHITE));
        title.add(UI.label(i.getType().label(), 15, WHITE));
        line1.add(title, BorderLayout.CENTER);
        JLabel age = UI.label(i.elapsedMinutes() + " min", 13, MUTED);
        age.setIcon(Icons.of(Icons.Kind.CLOCK, 14, MUTED));
        age.setToolTipText(i.getStatus().isActive() ? "Time since the call" : "Duration");
        line1.add(age, BorderLayout.EAST);

        JLabel where = UI.label(i.fullLocation(), 13, MUTED);
        where.setIcon(Icons.of(Icons.Kind.PIN, 14, MUTED));
        where.setBorder(new EmptyBorder(4, 10, 8, 0));

        JPanel badges = UI.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        badges.setBorder(new EmptyBorder(0, 2, 0, 0));
        badges.add(new UI.Pill(i.getSeverity().label(), sev));
        badges.add(new UI.Pill(i.getStatus().label(), statusColor(i.getStatus())));
        if (i.isPeopleTrapped()) badges.add(new UI.Pill("People trapped", DANGER));

        JPanel text = UI.transparent(new BorderLayout());
        text.add(line1, BorderLayout.NORTH);
        text.add(where, BorderLayout.CENTER);
        text.add(badges, BorderLayout.SOUTH);
        row.add(text, BorderLayout.CENTER);

        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.setToolTipText("Open " + i.getId());
        row.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { app.openIncident(i.getId()); }
            @Override public void mouseEntered(MouseEvent e) { row.setOutline(ACCENT); }
            @Override public void mouseExited(MouseEvent e) { row.setOutline(EDGE_SOFT); }
        });
        return row;
    }

    private JComponent unitRow(Unit u) {
        JPanel row = UI.transparent(new BorderLayout(10, 0));
        row.setBorder(new EmptyBorder(6, 2, 6, 2));
        Color c = unitColor(u.getStatus());
        JLabel dot = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(c);
                g2.fillOval(1, getHeight() / 2 - 5, 10, 10);
                g2.dispose();
            }
        };
        dot.setPreferredSize(new Dimension(12, 12));
        row.add(dot, BorderLayout.WEST);

        JPanel names = UI.transparent(new BorderLayout(0, 1));
        names.add(UI.bold(u.getCallSign(), 14, WHITE), BorderLayout.NORTH);
        names.add(UI.label(u.getType().label() + "  •  " + u.getStation(), 12, MUTED), BorderLayout.CENTER);
        row.add(names, BorderLayout.CENTER);

        JPanel state = UI.transparent(new BorderLayout(0, 1));
        JLabel status = UI.bold(u.getStatus().label(), 13, c);
        status.setHorizontalAlignment(JLabel.RIGHT);
        state.add(status, BorderLayout.NORTH);
        if (!u.getCurrentIncidentId().isEmpty()) {
            JLabel link = UI.label(u.getCurrentIncidentId(), 12, ACCENT);
            link.setHorizontalAlignment(JLabel.RIGHT);
            link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            link.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { app.openIncident(u.getCurrentIncidentId()); }
            });
            state.add(link, BorderLayout.CENTER);
        }
        row.add(state, BorderLayout.EAST);
        return row;
    }
}
