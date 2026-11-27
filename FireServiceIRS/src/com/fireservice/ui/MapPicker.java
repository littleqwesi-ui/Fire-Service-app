package com.fireservice.ui;

import com.fireservice.model.GhanaRegion;
import com.fireservice.model.Station;
import com.fireservice.service.GhanaStations;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.fireservice.ui.Theme.*;

/**
 * A simple offline map of Ghana for dropping a pin on the emergency location.
 * It draws a coordinate grid, an approximate outline of Ghana, the 16 region names and the fire stations
 * (no internet needed). Click to place the pin, drag to move the map, use the mouse wheel to zoom.
 * The real latitude and longitude of the pin are what get saved, and the pin is linked by a dashed line
 * to the fire station that will respond.
 */
final class MapPicker extends JComponent {
    /** Where the map opens when there is no pin yet: the middle of Ghana, zoomed out to show the whole country. */
    static final double HOME_LAT = 7.95;
    static final double HOME_LON = -1.03;
    static final int HOME_ZOOM = 6;

    /** Approximate outline of Ghana as {longitude, latitude} points, going clockwise from the south-west corner. */
    private static final double[][] GHANA = {
            {-3.11, 5.11}, {-3.07, 5.35}, {-2.95, 5.65}, {-3.05, 5.90}, {-3.25, 6.20}, {-3.26, 6.75}, {-2.95, 7.10},
            {-2.80, 7.60}, {-2.65, 8.05}, {-2.78, 8.80}, {-2.70, 9.45}, {-2.90, 9.95}, {-2.95, 10.65}, {-2.83, 11.00},
            {-1.98, 11.00}, {-1.10, 11.00}, {-0.45, 11.12}, {-0.14, 11.14}, {0.03, 11.00}, {-0.10, 10.70}, {0.40, 10.40},
            {0.40, 10.00}, {0.50, 9.45}, {0.35, 8.90}, {0.62, 8.45}, {0.55, 7.95}, {0.62, 7.55}, {0.65, 7.00},
            {0.62, 6.55}, {0.90, 6.30}, {1.20, 6.10}, {0.99, 5.92}, {0.63, 5.78}, {-0.02, 5.67}, {-0.20, 5.55},
            {-0.42, 5.52}, {-0.63, 5.35}, {-1.25, 5.10}, {-1.76, 4.88}, {-2.10, 4.73}, {-2.24, 4.86}, {-2.88, 5.05}};

    private static final int MIN_ZOOM = 5, MAX_ZOOM = 18;
    private static final String DEFAULT_TIP = "Click to drop the pin. Drag to move the map. Scroll to zoom. Hover a red dot to see the fire station.";

    private double centerLat = HOME_LAT, centerLon = HOME_LON;
    private int zoom = HOME_ZOOM;
    private Double pinLat, pinLon;
    private Station responder;
    private final List<Runnable> listeners = new ArrayList<>();

    private Point pressAt, lastDrag;
    private boolean dragged;

    MapPicker() {
        setPreferredSize(new Dimension(400, 280));
        setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        setToolTipText(DEFAULT_TIP);
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                pressAt = lastDrag = e.getPoint();
                dragged = false;
                requestFocusInWindow();
            }
            @Override public void mouseDragged(MouseEvent e) {
                if (pressAt == null) return;
                if (!dragged && e.getPoint().distance(pressAt) < 5) return;
                dragged = true;
                double wx = worldX(centerLon) - (e.getX() - lastDrag.x);
                double wy = worldY(centerLat) - (e.getY() - lastDrag.y);
                centerLon = lonOf(wx);
                centerLat = latOf(wy);
                lastDrag = e.getPoint();
                repaint();
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (pressAt != null && !dragged) {
                    double lat = latAt(e.getY());
                    double lon = lonAt(e.getX());
                    setPin(lat, lon);
                    fire();
                }
                pressAt = null;
            }
            @Override public void mouseMoved(MouseEvent e) {
                Station st = stationAt(e.getPoint());
                setToolTipText(st == null ? DEFAULT_TIP : st.name() + " - " + st.region().fullName());
            }
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                zoomBy(e.getWheelRotation() < 0 ? 1 : -1, e.getPoint());
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
    }

    void addPinListener(Runnable r) { listeners.add(r); }

    private void fire() { for (Runnable r : listeners) r.run(); }

    /** The pin as {lat, lon}, or null when none has been placed. */
    Double[] pin() {
        return pinLat == null ? null : new Double[]{pinLat, pinLon};
    }

    void setPin(double lat, double lon) {
        pinLat = lat;
        pinLon = lon;
        repaint();
    }

    void clearPin() {
        pinLat = pinLon = null;
        repaint();
    }

    /** The fire station that will respond: it is highlighted and joined to the pin by a dashed line. */
    void setResponder(Station station) {
        responder = station;
        repaint();
    }

    /** Moves the map so a station is in the middle (used when someone picks a station from the list). */
    void showStation(Station st) {
        if (st == null) return;
        centerLat = st.latitude();
        centerLon = st.longitude();
        if (zoom < 8) zoom = 8;
        repaint();
    }

    private Station stationAt(Point p) {
        Station best = null;
        double bestD = 9;
        for (Station st : GhanaStations.ALL) {
            double d = p.distance(pxX(st.longitude()), pxY(st.latitude()));
            if (d < bestD) {
                bestD = d;
                best = st;
            }
        }
        return best;
    }

    void centerOnPin() {
        if (pinLat != null) {
            centerLat = pinLat;
            centerLon = pinLon;
            if (zoom < 15) zoom = 15;
            repaint();
        }
    }

    void zoomBy(int delta, Point focus) {
        int z = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom + delta));
        if (z == zoom) return;
        if (focus != null) {
            // keep the point under the mouse where it is
            double lat = latAt(focus.y), lon = lonAt(focus.x);
            zoom = z;
            centerLon = lonOf(worldX(lon) - (focus.x - getWidth() / 2.0));
            centerLat = latOf(worldY(lat) - (focus.y - getHeight() / 2.0));
        } else {
            zoom = z;
        }
        repaint();
    }

    // --------------------------------------------------- Web Mercator maths

    private double scale() { return 256.0 * Math.pow(2, zoom); }

    private double worldX(double lon) { return (lon + 180.0) / 360.0 * scale(); }

    private double worldY(double lat) {
        double r = Math.toRadians(Math.max(-85, Math.min(85, lat)));
        return (1 - Math.log(Math.tan(r) + 1 / Math.cos(r)) / Math.PI) / 2 * scale();
    }

    private double lonOf(double wx) { return wx / scale() * 360.0 - 180.0; }

    private double latOf(double wy) {
        double n = Math.PI - 2 * Math.PI * wy / scale();
        return Math.toDegrees(Math.atan(Math.sinh(n)));
    }

    private double lonAt(int px) { return lonOf(worldX(centerLon) + (px - getWidth() / 2.0)); }

    private double latAt(int py) { return latOf(worldY(centerLat) + (py - getHeight() / 2.0)); }

    private int pxX(double lon) { return (int) Math.round(worldX(lon) - worldX(centerLon) + getWidth() / 2.0); }

    private int pxY(double lat) { return (int) Math.round(worldY(lat) - worldY(centerLat) + getHeight() / 2.0); }

    // ----------------------------------------------------------- painting

    /** Grid spacing in degrees that gives roughly one line every 80 pixels. */
    private double step() {
        double degPerPixel = 360.0 / scale();
        double target = degPerPixel * 80;
        double[] nice = {0.0005, 0.001, 0.002, 0.005, 0.01, 0.02, 0.05, 0.1, 0.2, 0.5, 1, 2, 5, 10, 20};
        for (double n : nice) if (n >= target) return n;
        return 30;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        g.setColor(new Color(22, 26, 34));
        g.fillRect(0, 0, w, h);

        double step = step();
        g.setFont(font(Font.PLAIN, 10));
        FontMetrics fm = g.getFontMetrics();

        double west = lonAt(0), east = lonAt(w), north = latAt(0), south = latAt(h);
        g.setStroke(new BasicStroke(1f));
        for (double lon = Math.floor(west / step) * step; lon <= east; lon += step) {
            int x = pxX(lon);
            g.setColor(isMajor(lon, step) ? new Color(58, 66, 84) : new Color(38, 44, 57));
            g.drawLine(x, 0, x, h);
            g.setColor(MUTED);
            g.drawString(label(lon, step), x + 3, h - 4);
        }
        for (double lat = Math.floor(south / step) * step; lat <= north; lat += step) {
            int y = pxY(lat);
            g.setColor(isMajor(lat, step) ? new Color(58, 66, 84) : new Color(38, 44, 57));
            g.drawLine(0, y, w, y);
            g.setColor(MUTED);
            g.drawString(label(lat, step), 4, y - 3);
        }

        drawGhana(g);
        drawStations(g, fm);
        drawRoute(g, fm);
        g.setFont(font(Font.PLAIN, 10));

        // little compass note and scale
        g.setColor(new Color(255, 255, 255, 90));
        g.drawString("N \u2191", w - 26, 16);
        String hint = pinLat == null ? "Click the map to drop the pin" : "Click to move the pin";
        g.setColor(new Color(0, 0, 0, 120));
        g.fillRoundRect(8, 8, fm.stringWidth(hint) + 14, 22, 10, 10);
        g.setColor(WHITE);
        g.drawString(hint, 15, 23);

        if (pinLat != null) drawPin(g, pxX(pinLon), pxY(pinLat));

        g.setColor(EDGE_SOFT);
        g.drawRect(0, 0, w - 1, h - 1);
        g.dispose();
    }

    private void drawGhana(Graphics2D g) {
        Path2D.Float land = new Path2D.Float();
        for (int i = 0; i < GHANA.length; i++) {
            int x = pxX(GHANA[i][0]), y = pxY(GHANA[i][1]);
            if (i == 0) land.moveTo(x, y);
            else land.lineTo(x, y);
        }
        land.closePath();
        g.setColor(new Color(34, 42, 56, 190));
        g.fill(land);
        g.setColor(new Color(110, 124, 150));
        g.setStroke(new BasicStroke(1.4f));
        g.draw(land);

        if (zoom <= 9) {
            g.setFont(font(Font.BOLD, zoom <= 6 ? 9 : 11));
            FontMetrics rm = g.getFontMetrics();
            g.setColor(new Color(255, 255, 255, 120));
            for (GhanaRegion r : GhanaRegion.values()) {
                String name = r.label();
                g.drawString(name, pxX(r.labelLon()) - rm.stringWidth(name) / 2, pxY(r.labelLat()));
            }
        }
    }

    private void drawStations(Graphics2D g, FontMetrics fm) {
        int w = getWidth(), h = getHeight();
        boolean names = zoom >= 8;
        g.setFont(font(Font.PLAIN, 10));
        FontMetrics m = g.getFontMetrics();
        for (Station st : GhanaStations.ALL) {
            int x = pxX(st.longitude()), y = pxY(st.latitude());
            if (x < -20 || y < -20 || x > w + 20 || y > h + 20) continue;
            boolean chosen = st == responder;
            int r = chosen ? 6 : (zoom <= 6 ? 3 : 4);
            g.setColor(chosen ? SUCCESS : DANGER);
            g.fillOval(x - r, y - r, r * 2, r * 2);
            g.setColor(WHITE);
            g.setStroke(new BasicStroke(chosen ? 2f : 1f));
            g.drawOval(x - r, y - r, r * 2, r * 2);
            if (names || chosen) {
                String t = st.town();
                g.setColor(new Color(0, 0, 0, 140));
                g.fillRoundRect(x + r + 3, y - 8, m.stringWidth(t) + 8, 15, 6, 6);
                g.setColor(chosen ? SUCCESS : WHITE);
                g.drawString(t, x + r + 7, y + 3);
            }
        }
    }

    private void drawRoute(Graphics2D g, FontMetrics fm) {
        if (pinLat == null || responder == null) return;
        int x1 = pxX(pinLon), y1 = pxY(pinLat), x2 = pxX(responder.longitude()), y2 = pxY(responder.latitude());
        g.setColor(SUCCESS);
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{6f, 5f}, 0f));
        g.drawLine(x1, y1, x2, y2);
        double km = GhanaStations.distanceKm(responder, pinLat, pinLon);
        String t = String.format(Locale.ENGLISH, "%.1f km", km);
        int mx = (x1 + x2) / 2, my = (y1 + y2) / 2;
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRoundRect(mx + 4, my + 4, fm.stringWidth(t) + 10, 16, 8, 8);
        g.setColor(SUCCESS);
        g.drawString(t, mx + 9, my + 16);
    }

    private static boolean isMajor(double v, double step) {
        double k = Math.round(v / step);
        return Math.abs(k % 5) < 1e-6;
    }

    private static String label(double v, double step) {
        int decimals = step >= 1 ? 0 : step >= 0.1 ? 1 : step >= 0.01 ? 2 : step >= 0.001 ? 3 : 4;
        return String.format(Locale.ENGLISH, "%." + decimals + "f", v);
    }

    private void drawPin(Graphics2D g, int x, int y) {
        // soft shadow
        g.setColor(new Color(0, 0, 0, 90));
        g.fillOval(x - 8, y - 3, 16, 7);
        Path2D.Float pin = new Path2D.Float();
        pin.moveTo(x, y);
        pin.curveTo(x - 6, y - 12, x - 13, y - 18, x - 13, y - 27);
        pin.curveTo(x - 13, y - 36, x - 6, y - 42, x, y - 42);
        pin.curveTo(x + 6, y - 42, x + 13, y - 36, x + 13, y - 27);
        pin.curveTo(x + 13, y - 18, x + 6, y - 12, x, y);
        pin.closePath();
        g.setColor(PRIMARY);
        g.fill(pin);
        g.setColor(WHITE);
        g.setStroke(new BasicStroke(1.6f));
        g.draw(pin);
        g.fillOval(x - 5, y - 32, 10, 10);
    }
}
