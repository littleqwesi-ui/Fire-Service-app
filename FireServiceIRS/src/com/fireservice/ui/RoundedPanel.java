package com.fireservice.ui;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/** A card with rounded corners and a thin outline. */
public class RoundedPanel extends JPanel {
    private final int arc;
    private Color outline;

    public RoundedPanel(LayoutManager layout, int padding) {
        this(layout, padding, Theme.PANEL, Theme.EDGE, 18);
    }

    public RoundedPanel(LayoutManager layout, int padding, Color fill, Color outline, int arc) {
        super(layout);
        this.arc = arc;
        this.outline = outline;
        setBackground(fill);
        setOpaque(false);
        setBorder(new EmptyBorder(padding, padding, padding, padding));
    }

    public void setOutline(Color outline) {
        this.outline = outline;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, arc, arc);
        g2.setColor(getBackground());
        g2.fill(shape);
        if (outline != null) {
            g2.setColor(outline);
            g2.draw(shape);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
