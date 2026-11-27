package com.fireservice.ui;

import com.fireservice.model.Incident;
import com.fireservice.model.IncidentStatus;
import com.fireservice.model.IncidentType;
import com.fireservice.service.Exporter;

import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.fireservice.ui.Theme.*;

/** Register of every incident, with search, filters and CSV export. */
class IncidentsPanel extends JPanel implements Page {
    private static final String ALL_STATUS = "All statuses";
    private static final String ALL_TYPES = "All types";

    private final Portal app;
    private final IncidentModel model = new IncidentModel();
    private final JTable table = new JTable(model);
    private final TableRowSorter<IncidentModel> sorter = new TableRowSorter<>(model);
    private final JTextField search = UI.textField(60);
    private final JComboBox<Object> statusFilter;
    private final JComboBox<Object> typeFilter;
    private final JComboBox<String> periodFilter = UI.combo(new String[]{"Any time", "Today", "Last 7 days", "Last 30 days", "This year"});
    private final JLabel count = UI.label(" ", 13, MUTED);

    IncidentsPanel(Portal app) {
        super(new BorderLayout(0, 16));
        this.app = app;
        setBackground(BG);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        statusFilter = UI.combo(withAll(ALL_STATUS, IncidentStatus.values()));
        typeFilter = UI.combo(withAll(ALL_TYPES, IncidentType.values()));

        search.setToolTipText("Search by incident number, address, area, caller or description");
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        statusFilter.addActionListener(e -> applyFilter());
        typeFilter.addActionListener(e -> applyFilter());
        periodFilter.addActionListener(e -> applyFilter());

        JPanel filters = UI.transparent(new BorderLayout(12, 0));
        JLabel searchIcon = new JLabel(Icons.of(Icons.Kind.SEARCH, 20, MUTED));
        JPanel searchBox = UI.transparent(new BorderLayout(8, 0));
        searchBox.add(searchIcon, BorderLayout.WEST);
        searchBox.add(search, BorderLayout.CENTER);
        filters.add(searchBox, BorderLayout.CENTER);
        JPanel combos = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        for (JComboBox<?> cb : List.of(statusFilter, typeFilter, periodFilter)) {
            cb.setPreferredSize(new Dimension(190, search.getPreferredSize().height));
            combos.add(cb);
        }
        filters.add(combos, BorderLayout.EAST);

        UI.styleTable(table, (row, col) -> {
            Incident i = model.get(row);
            if (col == 4) return severityColor(i.getSeverity());
            if (col == 5) return statusColor(i.getStatus());
            return null;
        });
        table.setRowSorter(sorter);
        int[] widths = {125, 165, 180, 250, 90, 120, 95};
        for (int c = 0; c < widths.length; c++) table.getColumnModel().getColumn(c).setPreferredWidth(widths[c]);
        table.getColumnModel().getColumn(0).setMinWidth(120);
        table.getColumnModel().getColumn(1).setMinWidth(160);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) openSelected();
            }
        });
        table.getInputMap().put(javax.swing.KeyStroke.getKeyStroke("ENTER"), "open");
        table.getActionMap().put("open", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { openSelected(); }
        });

        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14), 18, PANEL, EDGE_SOFT, 16);
        card.add(filters, BorderLayout.NORTH);
        card.add(UI.tableScroll(table), BorderLayout.CENTER);

        RoundButton open = UI.primary("Open selected");
        open.addActionListener(e -> openSelected());
        RoundButton export = UI.withIcon(UI.subtle("Export to CSV"), Icons.Kind.DOWNLOAD);
        export.addActionListener(e -> exportCsv());
        JPanel bottom = UI.transparent(new BorderLayout());
        bottom.add(count, BorderLayout.WEST);
        JPanel actions = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.add(export);
        actions.add(open);
        bottom.add(actions, BorderLayout.EAST);
        card.add(bottom, BorderLayout.SOUTH);

        add(card, BorderLayout.CENTER);
    }

    private static Object[] withAll(String all, Object[] values) {
        Object[] items = new Object[values.length + 1];
        items[0] = all;
        System.arraycopy(values, 0, items, 1, values.length);
        return items;
    }

    private void applyFilter() {
        Object status = statusFilter.getSelectedItem();
        Object type = typeFilter.getSelectedItem();
        LocalDateTime since = periodStart();
        String q = search.getText().trim().toLowerCase(Locale.ROOT);
        sorter.setRowFilter(new RowFilter<IncidentModel, Integer>() {
            @Override
            public boolean include(Entry<? extends IncidentModel, ? extends Integer> entry) {
                Incident i = model.get(entry.getIdentifier());
                if (status instanceof IncidentStatus && i.getStatus() != status) return false;
                if (type instanceof IncidentType && i.getType() != type) return false;
                if (since != null && i.getReportedAt().isBefore(since)) return false;
                if (q.isEmpty()) return true;
                return contains(i.getId(), q) || contains(i.getAddress(), q) || contains(i.getArea(), q)
                        || contains(i.getCallerName(), q) || contains(i.getCallerPhone(), q)
                        || contains(i.getDescription(), q) || contains(i.getType().label(), q);
            }
        });
        count.setText("Showing " + table.getRowCount() + " of " + model.getRowCount() + " incidents  •  double-click a row to open it");
    }

    private LocalDateTime periodStart() {
        LocalDate today = LocalDate.now();
        switch (periodFilter.getSelectedIndex()) {
            case 1: return today.atStartOfDay();
            case 2: return today.minusDays(7).atStartOfDay();
            case 3: return today.minusDays(30).atStartOfDay();
            case 4: return today.withDayOfYear(1).atStartOfDay();
            default: return null;
        }
    }

    private static boolean contains(String text, String q) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(q);
    }

    private void openSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UI.info(this, "Select an incident in the table first.");
            return;
        }
        app.openIncident(model.get(table.convertRowIndexToModel(row)).getId());
    }

    private void exportCsv() {
        List<Incident> shown = new ArrayList<>();
        for (int r = 0; r < table.getRowCount(); r++) shown.add(model.get(table.convertRowIndexToModel(r)));
        if (shown.isEmpty()) {
            UI.info(this, "There are no incidents to export with the current filters.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export incidents");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV spreadsheet (*.csv)", "csv"));
        chooser.setSelectedFile(new File("incidents-" + LocalDate.now() + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = chooser.getSelectedFile();
        if (!f.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) f = new File(f.getParentFile(), f.getName() + ".csv");
        try {
            Exporter.exportCsv(shown, f.toPath());
            UI.info(this, shown.size() + " incidents exported to:\n" + f.getAbsolutePath() + "\n\nOpen it with Excel or Google Sheets.");
        } catch (IOException ex) {
            UI.error(this, "Export failed: " + ex.getMessage());
        }
    }

    @Override
    public void onShow() {
        model.setIncidents(app.incidents().all());
        applyFilter();
    }

    private static class IncidentModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Incident", "Reported", "Type", "Location", "Severity", "Status", "Response"};
        private List<Incident> rows = new ArrayList<>();

        void setIncidents(List<Incident> list) {
            rows = new ArrayList<>(list);
            fireTableDataChanged();
        }

        Incident get(int row) { return rows.get(row); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int c) { return COLUMNS[c]; }

        @Override
        public Class<?> getColumnClass(int c) {
            switch (c) {
                case 1: return LocalDateTime.class;
                case 4: return com.fireservice.model.Severity.class;
                case 5: return IncidentStatus.class;
                case 6: return ResponseTime.class;
                default: return String.class;
            }
        }

        @Override
        public Object getValueAt(int r, int c) {
            Incident i = rows.get(r);
            switch (c) {
                case 0: return i.getId();
                case 1: return i.getReportedAt();
                case 2: return i.getType().label();
                case 3: return i.fullLocation();
                case 4: return i.getSeverity();
                case 5: return i.getStatus();
                default: return new ResponseTime(i.responseMinutes());
            }
        }
    }

    /** Sorts numerically but shows "12 min" or "-". */
    private static final class ResponseTime implements Comparable<ResponseTime> {
        final long minutes;

        ResponseTime(long minutes) { this.minutes = minutes; }

        @Override public int compareTo(ResponseTime o) { return Long.compare(minutes, o.minutes); }
        @Override public String toString() { return minutes < 0 ? "-" : minutes + " min"; }
    }
}
