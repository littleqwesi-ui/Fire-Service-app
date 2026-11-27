package com.fireservice.ui;

import com.fireservice.model.IncidentStatus;
import com.fireservice.model.Severity;
import com.fireservice.model.UnitStatus;

import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.plaf.BorderUIResource;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import java.awt.Color;
import java.awt.Font;

/** All colours and fonts in one place. Change these to restyle the whole app. */
public final class Theme {
    // Backgrounds (dark charcoal)
    public static final Color BG = new Color(17, 19, 24);
    public static final Color SIDEBAR = new Color(12, 13, 17);
    public static final Color PANEL = new Color(27, 30, 38);
    public static final Color PANEL_ALT = new Color(33, 37, 47);
    public static final Color INPUT = new Color(39, 43, 55);

    // Brand colours
    public static final Color PRIMARY = new Color(214, 48, 49);   // fire red
    public static final Color ACCENT = new Color(255, 138, 30);   // flame orange
    public static final Color AMBER = new Color(255, 196, 0);

    // Text and lines
    public static final Color WHITE = new Color(242, 244, 248);
    public static final Color MUTED = new Color(158, 165, 180);
    public static final Color EDGE = new Color(66, 72, 89);
    public static final Color EDGE_SOFT = new Color(50, 55, 69);
    public static final Color OUTLINE = new Color(120, 128, 148);

    // Signal colours
    public static final Color DANGER = new Color(255, 82, 82);
    public static final Color SUCCESS = new Color(46, 204, 113);
    public static final Color BLUE = new Color(77, 163, 255);
    public static final Color PURPLE = new Color(170, 130, 255);

    private static final String FAMILY = "SansSerif";

    private Theme() {}

    public static Font font(int style, int size) {
        return new Font(FAMILY, style, size);
    }

    public static Color severityColor(Severity s) {
        switch (s) {
            case LOW: return SUCCESS;
            case MEDIUM: return AMBER;
            case HIGH: return ACCENT;
            default: return DANGER;
        }
    }

    public static Color statusColor(IncidentStatus s) {
        switch (s) {
            case REPORTED: return DANGER;
            case DISPATCHED: return ACCENT;
            case ON_SCENE: return AMBER;
            case UNDER_CONTROL: return BLUE;
            case CLOSED: return SUCCESS;
            default: return MUTED;
        }
    }

    public static Color unitColor(UnitStatus s) {
        switch (s) {
            case AVAILABLE: return SUCCESS;
            case DISPATCHED: return ACCENT;
            case ON_SCENE: return AMBER;
            default: return MUTED;
        }
    }

    /** Makes standard Swing dialogs (JOptionPane, file chooser) match the dark theme. */
    public static void installDefaults() {
        color("Panel.background", PANEL);
        color("OptionPane.background", PANEL);
        color("OptionPane.messageForeground", WHITE);
        color("Label.foreground", WHITE);
        color("Button.background", PRIMARY);
        color("Button.foreground", WHITE);
        color("Button.select", PRIMARY.darker());
        color("Button.focus", ACCENT);
        color("CheckBox.foreground", WHITE);
        color("ToolTip.background", PANEL_ALT);
        color("ToolTip.foreground", WHITE);
        color("TextField.inactiveBackground", PANEL);
        color("TextField.inactiveForeground", MUTED);
        color("List.background", INPUT);
        color("List.foreground", WHITE);
        color("List.selectionBackground", PRIMARY);
        color("List.selectionForeground", WHITE);
        color("ComboBox.selectionBackground", PRIMARY);
        color("ComboBox.selectionForeground", WHITE);

        UIManager.put("Button.border", new BorderUIResource(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PRIMARY.darker()), BorderFactory.createEmptyBorder(8, 18, 8, 18))));
        UIManager.put("OptionPane.buttonPadding", 10);
        UIManager.put("OptionPane.messageFont", new FontUIResource(font(Font.PLAIN, 15)));
        UIManager.put("OptionPane.buttonFont", new FontUIResource(font(Font.BOLD, 14)));
        UIManager.put("Button.font", new FontUIResource(font(Font.BOLD, 14)));
        UIManager.put("Label.font", new FontUIResource(font(Font.PLAIN, 14)));
        UIManager.put("ToolTip.font", new FontUIResource(font(Font.PLAIN, 13)));
    }

    private static void color(String key, Color c) {
        UIManager.put(key, new ColorUIResource(c));
    }
}
