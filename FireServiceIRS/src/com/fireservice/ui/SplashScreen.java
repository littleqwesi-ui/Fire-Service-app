package com.fireservice.ui;

import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

import static com.fireservice.ui.Theme.*;

/**
 * The window shown while the program starts: a glowing logo, drifting embers,
 * a progress bar and a few friendly lines. Call {@link #open()}, then {@link #finish(Runnable)}.
 */
public class SplashScreen {
    private static final String[] LINES = {
            "Waking up the fire station…",
            "Checking the engines…",
            "Counting our crews…",
            "Polishing the ladders…",
            "Almost ready. Stay safe out there!"
    };
    private static final int MIN_MILLIS = 3200;

    private final JWindow window = new JWindow();
    private final Panel panel = new Panel();
    private final long started = System.nanoTime();
    private final Timer ticker;
    private Runnable whenDone;
    private boolean closing;

    public SplashScreen() {
        window.setContentPane(panel);
        window.setSize(640, 400);
        window.setLocationRelativeTo(null);
        window.setAlwaysOnTop(true);
        ticker = new Timer(16, e -> tick());
    }

    public void open() {
        window.setVisible(true);
        ticker.start();
    }

    /** Runs {@code then} once the splash has shown for its minimum time, then fades away. */
    public void finish(Runnable then) {
        whenDone = then;
    }

    private double elapsedMillis() {
        return (System.nanoTime() - started) / 1e6;
    }

    private void tick() {
        double ms = elapsedMillis();
        panel.progress = Math.min(1.0, ms / MIN_MILLIS);
        panel.repaint();
        if (!closing && whenDone != null && ms >= MIN_MILLIS) {
            closing = true;
            Runnable r = whenDone;
            r.run();                 // the main window appears behind the splash...
            fadeOut();               // ...while the splash fades away
        }
    }

    private void fadeOut() {
        Timer fade = new Timer(16, null);
        final float[] opacity = {1f};
        fade.addActionListener(e -> {
            opacity[0] -= 0.07f;
            if (opacity[0] <= 0f) {
                fade.stop();
                ticker.stop();
                window.dispose();
            } else {
                try { window.setOpacity(opacity[0]); } catch (Exception ignored) { /* not supported: just close */
                    fade.stop(); ticker.stop(); window.dispose();
                }
            }
        });
        fade.start();
    }

    private class Panel extends JPanel {
        double progress;
        private final Random rnd = new Random(3);
        private final float[] x = new float[30], y = new float[30], s = new float[30], v = new float[30];

        Panel() {
            setPreferredSize(new Dimension(640, 400));
            for (int i = 0; i < x.length; i++) {
                x[i] = rnd.nextFloat();
                y[i] = rnd.nextFloat();
                s[i] = 2f + rnd.nextFloat() * 3.5f;
                v[i] = 0.0015f + rnd.nextFloat() * 0.003f;
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            double t = elapsedMillis() / 1000.0;

            g2.setPaint(new GradientPaint(0, 0, new Color(52, 13, 15), w, h, new Color(10, 11, 15)));
            g2.fillRect(0, 0, w, h);

            // pulsing glow behind the logo
            float pulse = (float) (0.85 + 0.15 * Math.sin(t * 3.2));
            float r = 190 * pulse;
            g2.setPaint(new RadialGradientPaint(w / 2f, 150, r, new float[]{0f, 1f},
                    new Color[]{new Color(255, 120, 30, 120), new Color(255, 120, 30, 0)}));
            g2.fillRect(0, 0, w, h);

            // embers rising
            for (int i = 0; i < x.length; i++) {
                y[i] -= v[i];
                if (y[i] < -0.05f) { y[i] = 1.05f; x[i] = rnd.nextFloat(); }
                float life = 1f - Math.max(0f, Math.min(1f, y[i]));
                g2.setColor(new Color(255, 150 + (i * 9) % 80, 40, (int) (30 + 150 * life)));
                g2.fillOval((int) (x[i] * w + Math.sin(t * 1.5 + i) * 6), (int) (y[i] * h), (int) s[i], (int) s[i]);
            }

            // logo: drops in with a little bounce over the first 0.7s
            double d = Math.min(1.0, t / 0.7);
            double ease = 1 - Math.pow(1 - d, 3);
            double bounce = d < 1 ? 0 : Math.sin(t * 3.2) * 2.5;
            int size = 96;
            int ly = (int) (50 - (1 - ease) * 60 + bounce);
            g2.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) ease));
            Icons.logo(size).paintIcon(this, g2, w / 2 - size / 2, ly);

            // title
            int a = (int) (255 * Math.min(1.0, Math.max(0.0, (t - 0.4) / 0.6)));
            g2.setComposite(java.awt.AlphaComposite.SrcOver.derive(a / 255f));
            centred(g2, "FIRE SERVICE", font(Font.BOLD, 34), WHITE, w, 205);
            centred(g2, "Incident Reporting System", font(Font.BOLD, 17), ACCENT, w, 235);
            g2.setComposite(java.awt.AlphaComposite.SrcOver);

            // progress bar
            int bw = 360, bh = 8, bx = (w - bw) / 2, by = 292;
            g2.setColor(new Color(255, 255, 255, 28));
            g2.fill(new RoundRectangle2D.Float(bx, by, bw, bh, bh, bh));
            double p = 1 - Math.pow(1 - progress, 2);   // starts quickly, settles gently
            int fill = (int) (bw * p);
            if (fill > 0) {
                g2.setPaint(new GradientPaint(bx, 0, PRIMARY, bx + bw, 0, AMBER));
                g2.fill(new RoundRectangle2D.Float(bx, by, Math.max(fill, bh), bh, bh, bh));
            }

            String line = LINES[Math.min(LINES.length - 1, (int) (progress * LINES.length))];
            centred(g2, line, font(Font.PLAIN, 14), MUTED, w, 332);
            centred(g2, "Serving and protecting our community", font(Font.PLAIN, 12), new Color(120, 126, 142), w, h - 20);
            g2.dispose();
        }

        private void centred(Graphics2D g2, String text, Font f, Color c, int w, int baseline) {
            g2.setFont(f);
            g2.setColor(c);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, (w - fm.stringWidth(text)) / 2, baseline);
        }
    }
}
