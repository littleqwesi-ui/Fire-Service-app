package com.fireservice.ui;

import com.fireservice.model.Role;
import com.fireservice.model.User;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.fireservice.ui.Theme.*;

/** Administrators add staff, change roles, disable accounts and reset passwords here. */
class UsersPanel extends JPanel implements Page {
    private final Portal app;
    private final UserModel model = new UserModel();
    private final JTable table = new JTable(model);
    private final JLabel summary = UI.label(" ", 13, MUTED);
    private final RoundButton edit = UI.subtle("Edit");
    private final RoundButton rename = UI.subtle("Change username");
    private final RoundButton reset = UI.withIcon(UI.subtle("Reset password"), Icons.Kind.KEY);

    UsersPanel(Portal app) {
        super(new BorderLayout(0, 16));
        this.app = app;
        setBackground(BG);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        UI.styleTable(table, (row, col) -> {
            User u = model.get(row);
            if (col == 3) return u.isActive() ? SUCCESS : MUTED;
            if (col == 2 && u.getRole() == Role.ADMIN) return ACCENT;
            return null;
        });
        table.setAutoCreateRowSorter(true);
        int[] widths = {130, 200, 170, 100, 230};
        for (int c = 0; c < widths.length; c++) table.getColumnModel().getColumn(c).setPreferredWidth(widths[c]);
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());

        RoundButton add = UI.withIcon(UI.primary("Add user"), Icons.Kind.PLUS);
        add.addActionListener(e -> addUser());
        edit.addActionListener(e -> editUser());
        rename.addActionListener(e -> renameUser());
        reset.addActionListener(e -> resetPassword());

        JPanel head = UI.transparent(new BorderLayout());
        JPanel titles = UI.transparent(new BorderLayout(0, 3));
        titles.add(UI.bold("Staff accounts", 18, WHITE), BorderLayout.NORTH);
        titles.add(UI.label("New users and reset passwords are temporary: the person must choose their own at next sign-in.",
                13, MUTED), BorderLayout.CENTER);
        head.add(titles, BorderLayout.WEST);
        JPanel ha = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        ha.add(add);
        head.add(ha, BorderLayout.EAST);

        JPanel bottom = UI.transparent(new BorderLayout());
        bottom.add(summary, BorderLayout.WEST);
        JPanel actions = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.add(rename);
        actions.add(reset);
        actions.add(edit);
        bottom.add(actions, BorderLayout.EAST);

        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14), 18, PANEL, EDGE_SOFT, 16);
        card.add(head, BorderLayout.NORTH);
        card.add(UI.tableScroll(table), BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    private User selected() {
        int r = table.getSelectedRow();
        return r < 0 ? null : model.get(table.convertRowIndexToModel(r));
    }

    private void updateButtons() {
        boolean has = selected() != null;
        edit.setEnabled(has);
        rename.setEnabled(has);
        reset.setEnabled(has);
    }

    private void addUser() {
        JTextField username = UI.textField(30);
        JTextField fullName = UI.textField(80);
        JComboBox<Role> role = UI.combo(Role.values());
        role.setSelectedItem(Role.DISPATCHER);
        JPasswordField temp = UI.passwordField();
        JPanel form = UI.transparent(new GridLayout(0, 2, 12, 12));
        form.add(UI.field("Username", username));
        form.add(UI.field("Full name", fullName));
        form.add(UI.field("Role", role));
        form.add(UI.field("Temporary password", temp));
        form.setPreferredSize(new Dimension(480, 150));
        while (JOptionPane.showConfirmDialog(this, form, "Add user", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, Icons.of(Icons.Kind.USER, 40, ACCENT)) == JOptionPane.OK_OPTION) {
            char[] pw = temp.getPassword();
            try {
                User u = app.auth().addUser(username.getText(), fullName.getText(), (Role) role.getSelectedItem(), pw);
                refresh();
                UI.info(this, "Account \"" + u.getUsername() + "\" created. Give them the temporary password;\n"
                        + "they will be asked to choose their own when they first sign in.");
                return;
            } catch (IllegalArgumentException ex) {
                UI.error(this, ex.getMessage());
            } catch (IOException ex) {
                UI.error(this, "Could not save: " + ex.getMessage());
                return;
            } finally {
                Arrays.fill(pw, '\0');
            }
        }
    }

    private void editUser() {
        User u = selected();
        if (u == null) return;
        JTextField fullName = UI.textField(80);
        fullName.setText(u.getFullName());
        JComboBox<Role> role = UI.combo(Role.values());
        role.setSelectedItem(u.getRole());
        JCheckBox active = new JCheckBox("Account active (untick to block sign-in)", u.isActive());
        active.setOpaque(false);
        active.setForeground(WHITE);
        active.setFont(font(Font.PLAIN, 14));
        JPanel form = UI.transparent(new GridLayout(0, 1, 0, 12));
        form.add(UI.field("Full name", fullName));
        form.add(UI.field("Role", role));
        form.add(active);
        form.setPreferredSize(new Dimension(400, 190));
        while (JOptionPane.showConfirmDialog(this, form, "Edit " + u.getUsername(), JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, Icons.of(Icons.Kind.USER, 40, ACCENT)) == JOptionPane.OK_OPTION) {
            try {
                app.auth().updateUser(u, fullName.getText(), (Role) role.getSelectedItem(), active.isSelected());
                refresh();
                if (u == app.user()) app.updateUserBox();
                return;
            } catch (IllegalArgumentException ex) {
                UI.error(this, ex.getMessage());
            } catch (IOException ex) {
                UI.error(this, "Could not save: " + ex.getMessage());
                return;
            }
        }
    }

    private void renameUser() {
        User u = selected();
        if (u == null) return;
        String name = (String) JOptionPane.showInputDialog(this, "New username for " + u.getFullName() + ":",
                "Change username", JOptionPane.PLAIN_MESSAGE, null, null, u.getUsername());
        if (name == null) return;
        try {
            app.auth().rename(u, name);
            refresh();
            if (u == app.user()) app.updateUserBox();
            UI.info(this, u.getFullName() + " now signs in as \"" + u.getUsername() + "\".");
        } catch (IllegalArgumentException ex) {
            UI.error(this, ex.getMessage());
        } catch (IOException ex) {
            UI.error(this, "Could not save: " + ex.getMessage());
        }
    }

    private void resetPassword() {
        User u = selected();
        if (u == null) return;
        JPasswordField temp = UI.passwordField();
        JPanel form = UI.transparent(new BorderLayout(0, 10));
        form.add(UI.paragraph("Set a temporary password for " + u.getFullName() + ". They must change it at their next sign-in. "
                + "This also unlocks the account if it was locked out.", 380, 14, WHITE), BorderLayout.NORTH);
        form.add(UI.field("Temporary password", temp), BorderLayout.CENTER);
        if (JOptionPane.showConfirmDialog(this, form, "Reset password", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, Icons.of(Icons.Kind.KEY, 40, ACCENT)) != JOptionPane.OK_OPTION) return;
        char[] pw = temp.getPassword();
        try {
            app.auth().resetPassword(u, pw);
            refresh();
            UI.info(this, "Password reset. Tell " + u.getFullName() + " the temporary password in person.");
        } catch (IllegalArgumentException ex) {
            UI.error(this, ex.getMessage());
        } catch (IOException ex) {
            UI.error(this, "Could not save: " + ex.getMessage());
        } finally {
            Arrays.fill(pw, '\0');
        }
    }

    private void refresh() {
        List<User> users = app.auth().allUsers();
        model.setUsers(users);
        int active = 0;
        for (User u : users) if (u.isActive()) active++;
        summary.setText(users.size() + " accounts  •  " + active + " active");
        updateButtons();
    }

    @Override
    public void onShow() {
        refresh();
    }

    private static class UserModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Username", "Full name", "Role", "Status", "Password"};
        private List<User> rows = new ArrayList<>();

        void setUsers(List<User> users) {
            rows = new ArrayList<>(users);
            fireTableDataChanged();
        }

        User get(int r) { return rows.get(r); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int c) { return COLUMNS[c]; }

        @Override
        public Object getValueAt(int r, int c) {
            User u = rows.get(r);
            switch (c) {
                case 0: return u.getUsername();
                case 1: return u.getFullName();
                case 2: return u.getRole().label();
                case 3: return u.isActive() ? "Active" : "Disabled";
                default: return u.isMustChangePassword() ? "Must change at next sign-in" : "Set by user";
            }
        }
    }
}
