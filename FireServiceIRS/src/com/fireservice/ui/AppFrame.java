package com.fireservice.ui;

import com.fireservice.model.Role;
import com.fireservice.model.User;
import com.fireservice.service.AuthService;
import com.fireservice.service.IncidentService;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.Arrays;

import static com.fireservice.ui.Theme.*;

/**
 * The application window. It owns the session: sign-in, the forced first-time password change
 * and sign-out. After sign-in it opens the portal that matches the user's role:
 * {@link AdminPortal} for administrators, {@link StaffPortal} for dispatchers and officers.
 */
public class AppFrame extends JFrame {
    private final IncidentService incidents;
    private final AuthService auth;

    private final CardLayout rootCards = new CardLayout();
    private final JPanel root = new JPanel(rootCards);
    private final LoginPanel loginPanel;
    private Portal portal;
    private User user;
    private boolean guest;

    public AppFrame(IncidentService incidents, AuthService auth) {
        this.incidents = incidents;
        this.auth = auth;

        setTitle("Fire Service Incident Reporting System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setIconImage(Icons.logoImage(64));
        setMinimumSize(new Dimension(1180, 760));
        setSize(1360, 860);
        setLocationRelativeTo(null);

        loginPanel = new LoginPanel(this);
        root.add(loginPanel, "login");
        setContentPane(root);
        rootCards.show(root, "login");
    }

    // ---------------------------------------------------------------- session

    /** Staff entrance: no username or password. Actions are logged as "Duty Staff". */
    void openStaff() {
        guest = true;
        user = new User("staff", "Duty Staff", Role.DISPATCHER, "", true, false);
        openPortal();
    }

    void login(User u) {
        guest = false;
        user = u;
        if (u.isMustChangePassword() && !forcePasswordChange()) {
            user = null;
            return;
        }
        openPortal();
    }

    private void openPortal() {
        // A fresh portal for every sign-in, so nothing from the previous user is left on screen.
        portal = user.getRole() == Role.ADMIN ? new AdminPortal(this) : new StaffPortal(this);
        root.add(portal, "portal");
        rootCards.show(root, "portal");
        portal.start();
    }

    public void logout() {
        user = null;
        if (portal != null) {
            portal.stop();
            root.remove(portal);
            portal = null;
        }
        rootCards.show(root, "login");
        loginPanel.reset();
    }

    /** First sign-in (or after a reset): the user must pick their own password. */
    private boolean forcePasswordChange() {
        while (true) {
            JPasswordField a = UI.passwordField();
            JPasswordField b = UI.passwordField();
            JPanel form = UI.transparent(new GridLayout(0, 1, 0, 12));
            form.setPreferredSize(new Dimension(380, 210));
            form.add(UI.paragraph("Welcome, " + user.getFullName() + ". For security you must choose your own "
                    + "password before continuing.", 370, 14, WHITE));
            form.add(UI.field("New password (8+ characters, letters and numbers)", a));
            form.add(UI.field("Repeat new password", b));
            int r = JOptionPane.showConfirmDialog(this, form, "Choose a new password",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE, Icons.of(Icons.Kind.KEY, 40, ACCENT));
            char[] p1 = a.getPassword(), p2 = b.getPassword();
            try {
                if (r != JOptionPane.OK_OPTION) return false;
                if (!Arrays.equals(p1, p2)) {
                    UI.error(this, "The two passwords don't match.");
                    continue;
                }
                auth.setPassword(user, p1);
                UI.info(this, "Password saved. Use it next time you sign in.");
                return true;
            } catch (IllegalArgumentException ex) {
                UI.error(this, ex.getMessage());
            } catch (IOException ex) {
                UI.error(this, "Could not save the password: " + ex.getMessage());
                return false;
            } finally {
                Arrays.fill(p1, '\0');
                Arrays.fill(p2, '\0');
            }
        }
    }

    public User user() { return user; }
    public boolean isGuest() { return guest; }
    public IncidentService incidents() { return incidents; }
    public AuthService auth() { return auth; }
}
