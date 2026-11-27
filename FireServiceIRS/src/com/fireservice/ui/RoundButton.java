package com.fireservice.ui;

import javax.swing.JButton;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/** Rounded button with hover, pressed, disabled and keyboard-focus states. */
public class RoundButton extends JButton {
    private static final int ARC = 16;
    private Color fill;
    private Color outline;

    public RoundButton(String text, Color fill, Color foreground, Color outline) {
        super(text);
        this.fill = fill;
        this.outline = outline;
        setForeground(foreground);
        setFont(Theme.font(Font.BOLD, 14));
        setBorder(new EmptyBorder(10, 20, 10, 20));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setIconTextGap(10);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    public void setFill(Color fill) {
        this.fill = fill;
        repaint();
    }

    public void setOutline(Color outline) {
        this.outline = outline;
        repaint();
    }

    /** Makes the button bigger, for the main calls to action. */
    public RoundButton large() {
        setFont(Theme.font(Font.BOLD, 16));
        setBorder(new EmptyBorder(15, 28, 15, 28));
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color c = fill;
        if (!isEnabled()) c = mix(fill, Theme.BG, 0.55f);
        else if (getModel().isPressed()) c = c.darker();
        else if (getModel().isRollover()) c = mix(c, Color.WHITE, 0.14f);

        float w = getWidth(), h = getHeight();
        g2.setColor(c);
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, ARC, ARC));

        if (outline != null) {
            g2.setColor(isEnabled() ? outline : mix(outline, Theme.BG, 0.6f));
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(new RoundRectangle2D.Float(0.8f, 0.8f, w - 1.6f, h - 1.6f, ARC, ARC));
        }
        if (isFocusOwner()) {
            g2.setColor(Theme.ACCENT);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new RoundRectangle2D.Float(2, 2, w - 4, h - 4, ARC - 4, ARC - 4));
        }
        g2.dispose();
        super.paintComponent(g);
    }

    static Color mix(Color a, Color b, float amount) {
        float r = a.getRed() + (b.getRed() - a.getRed()) * amount;
        float gr = a.getGreen() + (b.getGreen() - a.getGreen()) * amount;
        float bl = a.getBlue() + (b.getBlue() - a.getBlue()) * amount;
        return new Color(Math.round(r), Math.round(gr), Math.round(bl));
    }
}
