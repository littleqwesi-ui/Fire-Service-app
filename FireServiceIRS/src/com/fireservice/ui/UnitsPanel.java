package com.fireservice.ui;

import com.fireservice.model.Role;
import com.fireservice.model.Unit;
import com.fireservice.model.UnitStatus;
import com.fireservice.model.UnitType;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static com.fireservice.ui.Theme.*;

/** The fleet: every engine, ladder, tanker, rescue and ambulance, and its current status. */
class UnitsPanel extends JPanel implements Page {
    private final Portal app;
    private final UnitModel model = new UnitModel();
    private final JTable table = new JTable(model);
    private final JLabel summary = UI.label(" ", 13, MUTED);
    private final RoundButton toggle = UI.subtle("Set out of service");
    private final RoundButton add = UI.withIcon(UI.primary("Add unit"), Icons.Kind.PLUS);
    private final RoundButton edit = UI.subtle("Edit");
    private final RoundButton remove = new RoundButton("Remove", BG, WHITE, DANGER);
    private final RoundButton openIncident = UI.subtle("Open incident");

    UnitsPanel(Portal app) {
        super(new BorderLayout(0, 16));
        this.app = app;
        setBackground(BG);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        UI.styleTable(table, (row, col) -> col == 5 ? unitColor(model.get(row).getStatus()) : null);
        table.setAutoCreateRowSorter(true);
        int[] widths = {70, 140, 150, 170, 70, 140, 140};
        for (int c = 0; c < widths.length; c++) table.getColumnModel().getColumn(c).setPreferredWidth(widths[c]);
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && app.user().getRole().canManageUnits()) editUnit();
            }
        });

        toggle.addActionListener(e -> toggleService());
        add.addActionListener(e -> addUnit());
        edit.addActionListener(e -> editUnit());
        remove.addActionListener(e -> removeUnit());
        openIncident.addActionListener(e -> {
            Unit u = selected();
            if (u != null && !u.getCurrentIncidentId().isEmpty()) app.openIncident(u.getCurrentIncidentId());
        });

        JPanel head = UI.transparent(new BorderLayout());
        JPanel titles = UI.transparent(new BorderLayout(0, 3));
        titles.add(UI.bold("Fleet", 18, WHITE), BorderLayout.NORTH);
        titles.add(UI.label("Units become busy automatically when dispatched and free again when released.", 13, MUTED), BorderLayout.CENTER);
        head.add(titles, BorderLayout.WEST);
        JPanel headActions = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        headActions.add(add);
        head.add(headActions, BorderLayout.EAST);

        JPanel bottom = UI.transparent(new BorderLayout());
        bottom.add(summary, BorderLayout.WEST);
        JPanel actions = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.add(openIncident);
        actions.add(toggle);
        actions.add(edit);
        actions.add(remove);
        bottom.add(actions, BorderLayout.EAST);

        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14), 18, PANEL, EDGE_SOFT, 16);
        card.add(head, BorderLayout.NORTH);
        card.add(UI.tableScroll(table), BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    private Unit selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.get(table.convertRowIndexToModel(row));
    }

    private void updateButtons() {
        Role role = app.user() == null ? Role.FIREFIGHTER : app.user().getRole();
        Unit u = selected();
        add.setVisible(role.canManageUnits());
        edit.setVisible(role.canManageUnits());
        remove.setVisible(role.canManageUnits());
        toggle.setVisible(role.canChangeUnitAvailability());
        edit.setEnabled(u != null);
        remove.setEnabled(u != null && u.getCurrentIncidentId().isEmpty());
        openIncident.setEnabled(u != null && !u.getCurrentIncidentId().isEmpty());
        boolean out = u != null && u.getStatus() == UnitStatus.OUT_OF_SERVICE;
        toggle.setText(out ? "Return to service" : "Set out of service");
        toggle.setEnabled(u != null && (u.isAvailable() || out));
    }

    private void toggleService() {
        Unit u = selected();
        if (u == null) return;
        boolean goingOut = u.getStatus() != UnitStatus.OUT_OF_SERVICE;
        try {
            app.incidents().setOutOfService(u, goingOut);
        } catch (IllegalStateException ex) {
            UI.error(this, ex.getMessage());
        } catch (IOException ex) {
            UI.error(this, "Could not save: " + ex.getMessage());
        }
        refresh(u.getId());
    }

    private void addUnit() {
        JTextField code = UI.textField(8);
        JTextField callSign = UI.textField(40);
        JComboBox<UnitType> type = UI.combo(UnitType.values());
        JTextField station = UI.textField(60);
        JTextField crew = UI.textField(2);
        crew.setText("4");
        JPanel form = unitForm(code, callSign, type, station, crew);
        while (JOptionPane.showConfirmDialog(this, form, "Add unit", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, Icons.of(Icons.Kind.TRUCK, 40, ACCENT)) == JOptionPane.OK_OPTION) {
            try {
                Unit u = app.incidents().addUnit(code.getText(), callSign.getText(), (UnitType) type.getSelectedItem(),
                        station.getText(), parseCrew(crew.getText()));
                refresh(u.getId());
                return;
            } catch (IllegalArgumentException ex) {
                UI.error(this, ex.getMessage());
            } catch (IOException ex) {
                UI.error(this, "Could not save: " + ex.getMessage());
                return;
            }
        }
    }

    private void editUnit() {
        Unit u = selected();
        if (u == null) return;
        JTextField code = UI.textField(8);
        code.setText(u.getId());
        code.setEnabled(false);
        JTextField callSign = UI.textField(40);
        callSign.setText(u.getCallSign());
        JComboBox<UnitType> type = UI.combo(UnitType.values());
        type.setSelectedItem(u.getType());
        JTextField station = UI.textField(60);
        station.setText(u.getStation());
        JTextField crew = UI.textField(2);
        crew.setText(String.valueOf(u.getCrewSize()));
        JPanel form = unitForm(code, callSign, type, station, crew);
        while (JOptionPane.showConfirmDialog(this, form, "Edit " + u.getCallSign(), JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, Icons.of(Icons.Kind.TRUCK, 40, ACCENT)) == JOptionPane.OK_OPTION) {
            try {
                app.incidents().updateUnit(u, callSign.getText(), (UnitType) type.getSelectedItem(),
                        station.getText(), parseCrew(crew.getText()));
                refresh(u.getId());
                return;
            } catch (IllegalArgumentException ex) {
                UI.error(this, ex.getMessage());
            } catch (IOException ex) {
                UI.error(this, "Could not save: " + ex.getMessage());
                return;
            }
        }
    }

    private void removeUnit() {
        Unit u = selected();
        if (u == null) return;
        int r = JOptionPane.showConfirmDialog(this, "Remove " + u.getCallSign() + " from the fleet?\n"
                + "Past incidents will still show its code (" + u.getId() + ").", "Remove unit", JOptionPane.YES_NO_OPTION);
        if (r != JOptionPane.YES_OPTION) return;
        try {
            app.incidents().removeUnit(u);
        } catch (IllegalStateException ex) {
            UI.error(this, ex.getMessage());
        } catch (IOException ex) {
            UI.error(this, "Could not save: " + ex.getMessage());
        }
        refresh(null);
    }

    private static JPanel unitForm(JTextField code, JTextField callSign, JComboBox<UnitType> type,
                                   JTextField station, JTextField crew) {
        JPanel form = UI.transparent(new GridLayout(0, 2, 12, 12));
        form.add(UI.field("Unit code (e.g. E4)", code));
        form.add(UI.field("Call sign (e.g. Engine 4)", callSign));
        form.add(UI.field("Type", type));
        form.add(UI.field("Crew size", crew));
        form.add(UI.field("Home station", station));
        form.setPreferredSize(new Dimension(460, 200));
        return form;
    }

    private static int parseCrew(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Crew size must be a number.");
        }
    }

    private void refresh(String selectId) {
        List<Unit> units = app.incidents().units();
        model.setUnits(units);
        int free = 0, busy = 0, out = 0;
        for (Unit u : units) {
            if (u.isAvailable()) free++;
            else if (u.getStatus() == UnitStatus.OUT_OF_SERVICE) out++;
            else busy++;
        }
        summary.setText(units.size() + " units  •  " + free + " available  •  " + busy + " on calls  •  " + out + " out of service");
        if (selectId != null) {
            for (int r = 0; r < table.getRowCount(); r++) {
                if (model.get(table.convertRowIndexToModel(r)).getId().equals(selectId)) table.setRowSelectionInterval(r, r);
            }
        }
        updateButtons();
    }

    @Override
    public void onShow() {
        refresh(null);
    }

    private static class UnitModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Code", "Call sign", "Type", "Station", "Crew", "Status", "Current incident"};
        private List<Unit> rows = new ArrayList<>();

        void setUnits(List<Unit> units) {
            rows = new ArrayList<>(units);
            fireTableDataChanged();
        }

        Unit get(int r) { return rows.get(r); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int c) { return COLUMNS[c]; }
        @Override public Class<?> getColumnClass(int c) { return c == 4 ? Integer.class : String.class; }

        @Override
        public Object getValueAt(int r, int c) {
            Unit u = rows.get(r);
            switch (c) {
                case 0: return u.getId();
                case 1: return u.getCallSign();
                case 2: return u.getType().label();
                case 3: return u.getStation();
                case 4: return u.getCrewSize();
                case 5: return u.getStatus().label();
                default: return u.getCurrentIncidentId().isEmpty() ? "-" : u.getCurrentIncidentId();
            }
        }
    }
}
