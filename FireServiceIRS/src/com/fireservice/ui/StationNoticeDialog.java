package com.fireservice.ui;

import com.fireservice.model.Incident;
import com.fireservice.service.StationNotice;

import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;

/**
 * Shows the alert text for the responsible fire station so the dispatcher can copy it into a phone call,
 * SMS, WhatsApp or email. The program does not send messages itself.
 */
final class StationNoticeDialog {
    private StationNoticeDialog() {}

    static void show(Component parent, Portal app, Incident incident) {
        JTextArea text = UI.textArea(14, 4000);
        text.setText(StationNotice.message(incident));
        text.setCaretPosition(0);
        JScrollPane scroll = UI.areaScroll(text);
        scroll.setPreferredSize(new Dimension(560, 330));
        JPanel body = UI.transparent(new BorderLayout(0, 10));
        body.add(UI.paragraph("This program does not send messages itself. Copy the text below and send it to the station "
                + "by phone, SMS, WhatsApp or email. You can edit it first.", 540, 13, Theme.MUTED), BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);

        String station = incident.getStation().isBlank() ? "the duty officer" : incident.getStation();
        int choice = JOptionPane.showOptionDialog(parent, body, "Notify " + station, JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, new Object[]{"Copy message", "Close"}, "Copy message");
        if (choice == 0) {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text.getText()), null);
            try {
                app.incidents().addNote(incident, "Alert message for " + station + " copied, to be sent by the dispatcher.", app.user());
            } catch (java.io.IOException ex) {
                UI.error(parent, "The message was copied, but the note could not be saved: " + ex.getMessage());
            }
        }
    }
}
