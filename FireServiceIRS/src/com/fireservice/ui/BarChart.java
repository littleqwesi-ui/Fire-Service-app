package com.fireservice.ui;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Simple bar chart drawn with Java2D: vertical bars (e.g. per month) or
 * horizontal bars (e.g. per incident type). Values are printed on each bar.
 */
class BarChart extends JComponent {
    private final boolean horizontal;
    private final Color color;
    private Map<String, Integer> data = new LinkedHashMap<>();

    BarChart(boolean horizontal, Color color, int preferredHeight) {
        this.horizontal = horizontal;
        this.color = color;
        setPreferredSize(new Dimension(300, preferredHeight));
        setOpaque(false);
    }

    void setData(Map<String, Integer> data) {
        this.data = new LinkedHashMap<>(data);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int max = 1;
        for (int v : data.values()) max = Math.max(max, v);
        if (data.isEmpty()) {
            g2.setColor(Theme.MUTED);
            g2.drawString("No data for this period", 10, 20);
        } else if (horizontal) {
            paintHorizontal(g2, max);
        } else {
            paintVertical(g2, max);
        }
        g2.dispose();
    }

    private void paintVertical(Graphics2D g2, int max) {
        int w = getWidth(), h = getHeight();
        int bottom = h - 26, top = 22;
        List<String> keys = new ArrayList<>(data.keySet());
        int n = keys.size();
        float slot = (float) w / n;
        float barW = Math.min(46, slot * 0.6f);

        g2.setColor(Theme.EDGE_SOFT);
        g2.drawLine(0, bottom, w, bottom);
        g2.setFont(Theme.font(Font.PLAIN, 12));
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i < n; i++) {
            int v = data.get(keys.get(i));
            float cx = slot * i + slot / 2;
            int barH = Math.round((bottom - top) * (v / (float) max));
            g2.setColor(color);
            g2.fillRoundRect(Math.round(cx - barW / 2), bottom - barH, Math.round(barW), barH, 6, 6);
            g2.setColor(Theme.WHITE);
            String value = String.valueOf(v);
            g2.drawString(value, cx - fm.stringWidth(value) / 2f, bottom - barH - 6);
            g2.setColor(Theme.MUTED);
            String label = keys.get(i);
            g2.drawString(label, cx - fm.stringWidth(label) / 2f, h - 7);
        }
    }

    private void paintHorizontal(Graphics2D g2, int max) {
        int w = getWidth();
        g2.setFont(Theme.font(Font.PLAIN, 12));
        FontMetrics fm = g2.getFontMetrics();
        int labelW = 0;
        for (String k : data.keySet()) labelW = Math.max(labelW, fm.stringWidth(k));
        labelW += 12;
        int rowH = Math.max(18, Math.min(30, (getHeight() - 4) / Math.max(1, data.size())));
        int barArea = w - labelW - 36;
        int y = 2;
        for (Map.Entry<String, Integer> e : data.entrySet()) {
            g2.setColor(Theme.MUTED);
            g2.drawString(e.getKey(), 0, y + rowH / 2 + fm.getAscent() / 2 - 2);
            int barLen = Math.round(barArea * (e.getValue() / (float) max));
            g2.setColor(Theme.EDGE_SOFT);
            g2.fillRoundRect(labelW, y + 4, barArea, rowH - 8, 6, 6);
            g2.setColor(color);
            if (barLen > 0) g2.fillRoundRect(labelW, y + 4, barLen, rowH - 8, 6, 6);
            g2.setColor(Theme.WHITE);
            g2.drawString(String.valueOf(e.getValue()), labelW + barArea + 8, y + rowH / 2 + fm.getAscent() / 2 - 2);
            y += rowH;
        }
    }
}
