package com.fireservice.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * Icons drawn with Java2D, so the project needs no image files and they stay sharp at any size.
 * Each icon is designed on a 24 x 24 grid and scaled.
 */
public final class Icons {
    public enum Kind { FLAME, DASHBOARD, PLUS, LIST, TRUCK, CHART, USERS, USER, LOGOUT, CLOCK, PIN, PHONE,
        ALERT, CHECK, SEARCH, DOWNLOAD, NOTE, SHIELD, KEY }

    private Icons() {}

    public static Icon of(Kind kind, int size, Color color) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }

            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.translate(x, y);
                g2.scale(size / 24.0, size / 24.0);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                draw(kind, g2);
                g2.dispose();
            }
        };
    }

    /** The app logo: a white flame on a red-orange badge. */
    public static Icon logo(int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }

            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.translate(x, y);
                g2.setPaint(new GradientPaint(0, 0, Theme.ACCENT, 0, size, Theme.PRIMARY));
                g2.fill(new RoundRectangle2D.Float(0, 0, size, size, size * 0.32f, size * 0.32f));
                g2.scale(size / 24.0, size / 24.0);
                g2.translate(2.4, 2.2);
                g2.scale(0.8, 0.8);
                g2.setColor(Color.WHITE);
                g2.fill(flame());
                g2.setColor(new Color(255, 170, 60));
                g2.fill(innerFlame());
                g2.dispose();
            }
        };
    }

    public static BufferedImage logoImage(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        logo(size).paintIcon(null, g, 0, 0);
        g.dispose();
        return img;
    }

    private static Path2D flame() {
        GeneralPath p = new GeneralPath();
        p.moveTo(12, 1.5);
        p.curveTo(13, 6, 19.5, 8.5, 19.5, 15);
        p.curveTo(19.5, 19.5, 16, 22.5, 12, 22.5);
        p.curveTo(8, 22.5, 4.5, 19.5, 4.5, 15.5);
        p.curveTo(4.5, 12, 6.5, 10, 8, 8.5);
        p.curveTo(8, 11, 9, 12.5, 10.5, 13);
        p.curveTo(10, 9, 11, 5, 12, 1.5);
        p.closePath();
        return p;
    }

    private static Path2D innerFlame() {
        GeneralPath p = new GeneralPath();
        p.moveTo(12, 11.5);
        p.curveTo(13, 14, 15.5, 15, 15.5, 18);
        p.curveTo(15.5, 20, 14, 21.3, 12, 21.3);
        p.curveTo(10, 21.3, 8.5, 20, 8.5, 18.2);
        p.curveTo(8.5, 16, 10.5, 15, 12, 11.5);
        p.closePath();
        return p;
    }

    private static void draw(Kind kind, Graphics2D g) {
        switch (kind) {
            case FLAME:
                g.fill(flame());
                break;
            case DASHBOARD:
                g.draw(new RoundRectangle2D.Float(3, 3, 7.5f, 9, 2, 2));
                g.draw(new RoundRectangle2D.Float(13.5f, 3, 7.5f, 5.5f, 2, 2));
                g.draw(new RoundRectangle2D.Float(13.5f, 11.5f, 7.5f, 9.5f, 2, 2));
                g.draw(new RoundRectangle2D.Float(3, 15, 7.5f, 6, 2, 2));
                break;
            case PLUS:
                g.draw(new Ellipse2D.Float(2.5f, 2.5f, 19, 19));
                g.draw(new Line2D.Float(12, 7.5f, 12, 16.5f));
                g.draw(new Line2D.Float(7.5f, 12, 16.5f, 12));
                break;
            case LIST:
                for (int i = 0; i < 3; i++) {
                    float y = 6 + i * 6;
                    g.fill(new Ellipse2D.Float(3, y - 1.4f, 2.8f, 2.8f));
                    g.draw(new Line2D.Float(9, y, 21, y));
                }
                break;
            case TRUCK:
                g.draw(new RoundRectangle2D.Float(1.5f, 6, 13, 10.5f, 1.5f, 1.5f));
                GeneralPath cab = new GeneralPath();
                cab.moveTo(14.5, 9);
                cab.lineTo(19, 9);
                cab.lineTo(22.5, 13);
                cab.lineTo(22.5, 16.5);
                cab.lineTo(14.5, 16.5);
                g.draw(cab);
                g.fill(new Ellipse2D.Float(4, 15.5f, 4.5f, 4.5f));
                g.fill(new Ellipse2D.Float(15.5f, 15.5f, 4.5f, 4.5f));
                g.draw(new Line2D.Float(4, 3.5f, 12, 3.5f));
                g.draw(new Line2D.Float(5, 9.5f, 11, 9.5f));
                break;
            case CHART:
                g.draw(new Line2D.Float(3, 21, 21, 21));
                g.fill(new RoundRectangle2D.Float(5, 12, 3.5f, 7, 1, 1));
                g.fill(new RoundRectangle2D.Float(10.25f, 6, 3.5f, 13, 1, 1));
                g.fill(new RoundRectangle2D.Float(15.5f, 9.5f, 3.5f, 9.5f, 1, 1));
                break;
            case USERS:
                g.draw(new Ellipse2D.Float(5, 4, 7, 7));
                g.draw(new java.awt.geom.Arc2D.Float(2, 13, 13, 12, 0, 180, java.awt.geom.Arc2D.OPEN));
                g.draw(new java.awt.geom.Arc2D.Float(14.5f, 5, 6, 6, -90, 270, java.awt.geom.Arc2D.OPEN));
                g.draw(new java.awt.geom.Arc2D.Float(14, 14, 9, 10, 0, 90, java.awt.geom.Arc2D.OPEN));
                break;
            case USER:
                g.draw(new Ellipse2D.Float(8, 3, 8, 8));
                g.draw(new java.awt.geom.Arc2D.Float(4, 13.5f, 16, 14, 0, 180, java.awt.geom.Arc2D.OPEN));
                break;
            case LOGOUT:
                GeneralPath door = new GeneralPath();
                door.moveTo(10, 3.5);
                door.lineTo(4, 3.5);
                door.lineTo(4, 20.5);
                door.lineTo(10, 20.5);
                g.draw(door);
                g.draw(new Line2D.Float(9, 12, 21, 12));
                GeneralPath arrow = new GeneralPath();
                arrow.moveTo(16.5, 7.5);
                arrow.lineTo(21, 12);
                arrow.lineTo(16.5, 16.5);
                g.draw(arrow);
                break;
            case CLOCK:
                g.draw(new Ellipse2D.Float(2.5f, 2.5f, 19, 19));
                GeneralPath hands = new GeneralPath();
                hands.moveTo(12, 6.5);
                hands.lineTo(12, 12);
                hands.lineTo(16, 14.5);
                g.draw(hands);
                break;
            case PIN:
                GeneralPath pin = new GeneralPath();
                pin.moveTo(12, 22);
                pin.curveTo(12, 22, 4.5, 14.5, 4.5, 9.5);
                pin.curveTo(4.5, 5.3, 7.9, 2, 12, 2);
                pin.curveTo(16.1, 2, 19.5, 5.3, 19.5, 9.5);
                pin.curveTo(19.5, 14.5, 12, 22, 12, 22);
                pin.closePath();
                g.draw(pin);
                g.draw(new Ellipse2D.Float(9, 6.5f, 6, 6));
                break;
            case PHONE:
                g.draw(new RoundRectangle2D.Float(6.5f, 2, 11, 20, 3, 3));
                g.draw(new Line2D.Float(10.5f, 18.5f, 13.5f, 18.5f));
                break;
            case ALERT:
                GeneralPath tri = new GeneralPath();
                tri.moveTo(12, 2.5);
                tri.lineTo(22, 20.5);
                tri.lineTo(2, 20.5);
                tri.closePath();
                g.draw(tri);
                g.draw(new Line2D.Float(12, 9, 12, 14));
                g.fill(new Ellipse2D.Float(10.8f, 16.2f, 2.4f, 2.4f));
                break;
            case CHECK:
                GeneralPath tick = new GeneralPath();
                tick.moveTo(4.5, 12.5);
                tick.lineTo(9.5, 17.5);
                tick.lineTo(19.5, 6.5);
                g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(tick);
                break;
            case SEARCH:
                g.draw(new Ellipse2D.Float(3, 3, 13, 13));
                g.draw(new Line2D.Float(14.5f, 14.5f, 21, 21));
                break;
            case DOWNLOAD:
                g.draw(new Line2D.Float(12, 3, 12, 15));
                GeneralPath head = new GeneralPath();
                head.moveTo(7, 10.5);
                head.lineTo(12, 15.5);
                head.lineTo(17, 10.5);
                g.draw(head);
                GeneralPath tray = new GeneralPath();
                tray.moveTo(3.5, 15.5);
                tray.lineTo(3.5, 20.5);
                tray.lineTo(20.5, 20.5);
                tray.lineTo(20.5, 15.5);
                g.draw(tray);
                break;
            case NOTE:
                g.draw(new RoundRectangle2D.Float(4, 2.5f, 16, 19, 2.5f, 2.5f));
                g.draw(new Line2D.Float(8, 8, 16, 8));
                g.draw(new Line2D.Float(8, 12, 16, 12));
                g.draw(new Line2D.Float(8, 16, 13, 16));
                break;
            case SHIELD:
                GeneralPath sh = new GeneralPath();
                sh.moveTo(12, 2.5);
                sh.lineTo(20, 5.5);
                sh.curveTo(20, 13, 17, 18.5, 12, 21.5);
                sh.curveTo(7, 18.5, 4, 13, 4, 5.5);
                sh.closePath();
                g.draw(sh);
                break;
            case KEY:
                g.draw(new Ellipse2D.Float(2.5f, 9, 8, 8));
                g.draw(new Line2D.Float(10.5f, 13, 21, 13));
                g.draw(new Line2D.Float(17.5f, 13, 17.5f, 17));
                g.draw(new Line2D.Float(21, 13, 21, 16));
                break;
            default:
                g.draw(new Rectangle2D.Float(3, 3, 18, 18));
        }
    }
}
