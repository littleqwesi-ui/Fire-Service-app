package com.fireservice.ui;

import com.fireservice.model.User;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.Arrays;

import static com.fireservice.ui.Theme.*;

/** Every user can change their own username and password here. */
class AccountPanel extends JPanel implements Page {
    private final Portal app;
    private final JLabel name = UI.bold(" ", 22, WHITE);
    private final JLabel details = UI.label(" ", 14, MUTED);

    private final JTextField newUsername = UI.textField(30);
    private final JPasswordField usernamePassword = UI.passwordField();
    private final JLabel usernameMessage = UI.label(" ", 13, MUTED);

    private final JPasswordField current = UI.passwordField();
    private final JPasswordField fresh = UI.passwordField();
    private final JPasswordField repeat = UI.passwordField();
    private final JLabel passwordMessage = UI.label(" ", 13, MUTED);

    AccountPanel(Portal app) {
        super(new BorderLayout(0, 18));
        this.app = app;
        setBackground(BG);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        RoundedPanel profile = new RoundedPanel(new BorderLayout(18, 0), 22, PANEL, EDGE_SOFT, 16);
        profile.add(new JLabel(Icons.of(Icons.Kind.USER, 52, ACCENT)), BorderLayout.WEST);
        JPanel who = UI.transparent(new GridLayout(2, 1, 0, 4));
        who.add(name);
        who.add(details);
        profile.add(who, BorderLayout.CENTER);

        // ---- username
        RoundedPanel userCard = card("Change username", Icons.Kind.USER,
                "Your new username is used the next time you sign in. Your password stays the same.");
        JPanel uf = UI.transparent(new GridLayout(0, 1, 0, 12));
        uf.add(UI.field("New username", newUsername));
        uf.add(UI.field("Confirm with your password", usernamePassword));
        RoundButton saveUser = UI.primary("Save username");
        saveUser.addActionListener(e -> changeUsername());
        JPanel ufTop = UI.transparent(new BorderLayout()); // keeps the two fields at their natural height
        ufTop.add(uf, BorderLayout.NORTH);
        userCard.add(ufTop, BorderLayout.CENTER);
        userCard.add(footer(usernameMessage, saveUser), BorderLayout.SOUTH);

        // ---- password
        RoundedPanel pwCard = card("Change password", Icons.Kind.KEY,
                "At least 8 characters with letters and numbers. Don't reuse a password from another site.");
        JPanel pf = UI.transparent(new GridLayout(0, 1, 0, 12));
        pf.add(UI.field("Current password", current));
        pf.add(UI.field("New password", fresh));
        pf.add(UI.field("Repeat new password", repeat));
        RoundButton savePw = UI.primary("Save password");
        savePw.addActionListener(e -> changePassword());
        pwCard.add(pf, BorderLayout.CENTER);
        pwCard.add(footer(passwordMessage, savePw), BorderLayout.SOUTH);

        JPanel cards = UI.transparent(new GridLayout(1, 2, 18, 0));
        cards.add(userCard);
        cards.add(pwCard);
        JPanel holder = UI.transparent(new BorderLayout());
        holder.add(cards, BorderLayout.NORTH);

        add(profile, BorderLayout.NORTH);
        add(holder, BorderLayout.CENTER);
    }

    private static RoundedPanel card(String title, Icons.Kind icon, String help) {
        RoundedPanel c = new RoundedPanel(new BorderLayout(0, 16), 22, PANEL, EDGE_SOFT, 16);
        JPanel head = UI.transparent(new BorderLayout(0, 4));
        JLabel t = UI.bold(title, 18, WHITE);
        t.setIcon(Icons.of(icon, 20, ACCENT));
        t.setIconTextGap(10);
        head.add(t, BorderLayout.NORTH);
        head.add(UI.paragraph(help, 420, 13, MUTED), BorderLayout.CENTER);
        c.add(head, BorderLayout.NORTH);
        return c;
    }

    private static JPanel footer(JLabel message, RoundButton button) {
        JPanel f = UI.transparent(new BorderLayout(10, 0));
        f.add(message, BorderLayout.CENTER);
        JPanel b = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        b.add(button);
        f.add(b, BorderLayout.EAST);
        f.setPreferredSize(new Dimension(10, 44));
        return f;
    }

    private void changeUsername() {
        char[] pw = usernamePassword.getPassword();
        try {
            app.auth().changeOwnUsername(app.user(), newUsername.getText(), pw);
            ok(usernameMessage, "Saved. Sign in as \"" + app.user().getUsername() + "\" from now on.");
            usernamePassword.setText("");
            app.updateUserBox();
            onShowDetails();
        } catch (IllegalArgumentException ex) {
            fail(usernameMessage, ex.getMessage());
        } catch (IOException ex) {
            fail(usernameMessage, "Could not save: " + ex.getMessage());
        } finally {
            Arrays.fill(pw, '\0');
        }
    }

    private void changePassword() {
        char[] a = current.getPassword(), b = fresh.getPassword(), c = repeat.getPassword();
        try {
            if (!Arrays.equals(b, c)) {
                fail(passwordMessage, "The two new passwords don't match.");
                return;
            }
            app.auth().changePassword(app.user(), a, b);
            ok(passwordMessage, "Password changed.");
            current.setText("");
            fresh.setText("");
            repeat.setText("");
        } catch (IllegalArgumentException ex) {
            fail(passwordMessage, ex.getMessage());
        } catch (IOException ex) {
            fail(passwordMessage, "Could not save: " + ex.getMessage());
        } finally {
            Arrays.fill(a, '\0');
            Arrays.fill(b, '\0');
            Arrays.fill(c, '\0');
        }
    }

    private static void ok(JLabel l, String text) {
        l.setForeground(SUCCESS);
        l.setText(UI.wrapHtml(text, 300));
    }

    private static void fail(JLabel l, String text) {
        l.setForeground(DANGER);
        l.setText(UI.wrapHtml(text, 300));
    }

    private void onShowDetails() {
        User u = app.user();
        name.setText(u.getFullName());
        details.setText(u.getRole().label() + "   •   username: " + u.getUsername());
        newUsername.setText(u.getUsername());
    }

    @Override
    public void onShow() {
        onShowDetails();
        usernameMessage.setText(" ");
        passwordMessage.setText(" ");
    }
}
