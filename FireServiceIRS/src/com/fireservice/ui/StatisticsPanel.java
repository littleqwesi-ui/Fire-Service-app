package com.fireservice.ui;

import com.fireservice.model.Cause;
import com.fireservice.model.IncidentType;
import com.fireservice.service.Statistics;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.fireservice.ui.Theme.*;

/** Performance figures and charts for a chosen period. */
class StatisticsPanel extends JPanel implements Page {
    private static final String[] PERIODS = {"Last 30 days", "Last 3 months", "Last 6 months", "This year", "All time"};

    private final Portal app;
    private final JComboBox<String> period = UI.combo(PERIODS);
    private final JLabel total = value(), avg = value(), injuries = value(), fatalities = value(), damage = value(), closedRate = value();
    private final BarChart monthly = new BarChart(false, ACCENT, 230);
    private final BarChart byType = new BarChart(true, PRIMARY, 290);
    private final BarChart byCause = new BarChart(true, AMBER, 290);
    private final BarChart byRegion = new BarChart(true, BLUE, 290);

    StatisticsPanel(Portal app) {
        super(new BorderLayout(0, 18));
        this.app = app;
        setBackground(BG);
        setBorder(new EmptyBorder(22, 30, 24, 30));

        period.setSelectedIndex(2);
        period.addActionListener(e -> onShow());
        JPanel head = UI.transparent(new BorderLayout());
        head.add(UI.label("Figures below cover the selected period. The monthly chart always shows the last 6 months.", 14, MUTED),
                BorderLayout.WEST);
        JPanel p = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        p.add(UI.bold("Period", 13, MUTED));
        period.setPreferredSize(new java.awt.Dimension(180, 38));
        p.add(period);
        head.add(p, BorderLayout.EAST);

        JPanel tiles = UI.transparent(new GridLayout(1, 6, 14, 0));
        tiles.add(tile("Incidents", total, WHITE));
        tiles.add(tile("Avg response", avg, BLUE));
        tiles.add(tile("Closed", closedRate, SUCCESS));
        tiles.add(tile("Injuries", injuries, AMBER));
        tiles.add(tile("Fatalities", fatalities, DANGER));
        tiles.add(tile("Est. damage", damage, ACCENT));

        JPanel north = UI.transparent(new BorderLayout(0, 16));
        north.add(head, BorderLayout.NORTH);
        north.add(tiles, BorderLayout.CENTER);

        JPanel charts = UI.transparent(new BorderLayout(0, 18));
        charts.add(chartCard("Incidents per month", monthly), BorderLayout.NORTH);
        JPanel pair = UI.transparent(new GridLayout(1, 3, 18, 0));
        pair.add(chartCard("By incident type", byType));
        pair.add(chartCard("By region", byRegion));
        pair.add(chartCard("By cause (closed incidents)", byCause));
        charts.add(pair, BorderLayout.CENTER);

        add(north, BorderLayout.NORTH);
        add(charts, BorderLayout.CENTER);
    }

    private static JLabel value() {
        return UI.bold("-", 24, WHITE);
    }

    private static JPanel tile(String caption, JLabel value, Color color) {
        RoundedPanel t = new RoundedPanel(new BorderLayout(0, 4), 16, PANEL, EDGE_SOFT, 14);
        t.add(UI.label(caption.toUpperCase(), 11, MUTED), BorderLayout.NORTH);
        value.setForeground(color);
        t.add(value, BorderLayout.CENTER);
        return t;
    }

    private static JPanel chartCard(String title, JComponent chart) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14), 20, PANEL, EDGE_SOFT, 16);
        card.add(UI.bold(title, 16, WHITE), BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private LocalDateTime since() {
        LocalDate today = LocalDate.now();
        switch (period.getSelectedIndex()) {
            case 0: return today.minusDays(30).atStartOfDay();
            case 1: return today.minusMonths(3).atStartOfDay();
            case 2: return today.minusMonths(6).atStartOfDay();
            case 3: return today.withDayOfYear(1).atStartOfDay();
            default: return null;
        }
    }

    @Override
    public void onShow() {
        Statistics s = new Statistics(app.incidents().all(), since(), 6);
        total.setText(String.valueOf(s.total));
        avg.setText(Statistics.formatMinutes(s.averageResponseMinutes));
        closedRate.setText(s.total == 0 ? "-" : Math.round(100.0 * s.closed / s.total) + "%");
        injuries.setText(String.valueOf(s.injuries));
        fatalities.setText(String.valueOf(s.fatalities));
        damage.setText(String.format(Locale.ENGLISH, "%,d", s.damage));

        monthly.setData(s.byMonth);

        Map<String, Integer> types = new LinkedHashMap<>();
        List<Map.Entry<IncidentType, Integer>> t = new ArrayList<>(s.byType.entrySet());
        t.sort((a, b) -> b.getValue() - a.getValue());
        for (Map.Entry<IncidentType, Integer> e : t) if (e.getValue() > 0) types.put(e.getKey().label(), e.getValue());
        byType.setData(types);

        Map<String, Integer> causes = new LinkedHashMap<>();
        List<Map.Entry<Cause, Integer>> c = new ArrayList<>(s.byCause.entrySet());
        c.sort((a, b) -> b.getValue() - a.getValue());
        for (Map.Entry<Cause, Integer> e : c) causes.put(e.getKey().label(), e.getValue());
        byCause.setData(causes);

        Map<String, Integer> regions = new LinkedHashMap<>();
        List<Map.Entry<String, Integer>> r = new ArrayList<>(s.byRegion.entrySet());
        r.sort((a, b) -> b.getValue() - a.getValue());
        for (Map.Entry<String, Integer> e : r) regions.put(e.getKey(), e.getValue());
        byRegion.setData(regions);
    }
}
