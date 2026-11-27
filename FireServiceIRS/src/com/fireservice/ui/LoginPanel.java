package com.fireservice.ui;

import com.fireservice.model.Unit;
import com.fireservice.service.AuthService;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.BasicStroke;
import java.awt.Point;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Random;

import static com.fireservice.ui.Theme.*;

/**
 * Start screen: an animated dark backdrop with drifting embers, a live status strip,
 * and two doors: Staff (no password) and Administrator (sign in).
 */
class LoginPanel extends JPanel {
    private final AppFrame app;
    private final JTextField username = UI.textField(30);
    private final JPasswordField password = UI.passwordField();
    private final JLabel error = UI.label(" ", 13, DANGER);
    private final UI.Pill activePill = new UI.Pill();
    private final UI.Pill unitsPill = new UI.Pill();

    // --- animated background
    private static final int EMBERS = 46;
    private final float[] ex = new float[EMBERS], ey = new float[EMBERS], es = new float[EMBERS], ev = new float[EMBERS];
    private final Random rnd = new Random(7);
    private long start = System.nanoTime();
    // --- fire and firefighter
    private static final double BASE_FIRE = 0.34;
    private double fireTarget = BASE_FIRE;     // where the fire wants to be (wrong passwords push it up)
    private double fireShown = BASE_FIRE;      // what is drawn, eased towards the target
    private boolean busy;                      // the firefighter is working; ignore clicks
    private long seqStart;                     // nanoTime when the firefighter set off
    private Runnable afterSequence;
    private double fireAtSpray;
    private final List<double[]> drops = new ArrayList<>();   // x, y, vx, vy, life
    private final List<double[]> smoke = new ArrayList<>();   // x, y, radius, life
    private static final double RUN = 1.0, WAVE = 0.8, SPRAY = 1.8, PAUSE = 0.7;
    private final Reveal[] reveals = new Reveal[5];
    private long introStart = System.nanoTime();
    private final Timer animation = new Timer(33, e -> {
        for (int i = 0; i < EMBERS; i++) {
            ey[i] -= ev[i];
            ex[i] += (float) Math.sin((System.nanoTime() - start) / 1.2e9 + i) * 0.25f;
            if (ey[i] < -0.05f) { ey[i] = 1.05f; ex[i] = rnd.nextFloat(); }
        }
        fireShown += (fireTarget - fireShown) * (busy ? 1.0 : 0.07);
        stepSequence();
        double since = (System.nanoTime() - introStart) / 1e9;
        for (int i = 0; i < reveals.length; i++) if (reveals[i] != null) reveals[i].setProgress((since - 0.18 * i) / 0.75);
        repaint();
    });
    private final Timer statusTimer = new Timer(5000, e -> refreshStatus());

    LoginPanel(AppFrame app) {
        super(new GridBagLayout());
        this.app = app;
        setBackground(SIDEBAR);
        for (int i = 0; i < EMBERS; i++) {
            ex[i] = rnd.nextFloat();
            ey[i] = rnd.nextFloat();
            es[i] = 2f + rnd.nextFloat() * 4f;
            ev[i] = 0.0007f + rnd.nextFloat() * 0.0016f;
        }
        refreshStatus();
        add(buildContent());
    }

    // ----------------------------------------------------------------- layout

    private JPanel buildContent() {
        JPanel box = UI.transparent(null);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JPanel brand = UI.transparent(new FlowLayout(FlowLayout.CENTER, 16, 0));
        brand.add(new JLabel(Icons.logo(60)));
        JPanel names = UI.transparent(new GridLayout(2, 1, 0, 0));
        names.add(UI.bold("FIRE SERVICE", 30, WHITE));
        names.add(UI.bold("Incident Reporting System", 16, ACCENT));
        brand.add(names);
        centre(box, reveal(0, brand), 26);

        JLabel hello = UI.bold(greeting() + ".", 30, WHITE);
        hello.setHorizontalAlignment(JLabel.CENTER);
        JLabel tag = UI.label("Ready to get started?", 17, MUTED);
        tag.setHorizontalAlignment(JLabel.CENTER);
        JPanel welcome = UI.transparent(new BorderLayout(0, 4));
        welcome.add(hello, BorderLayout.NORTH);
        welcome.add(tag, BorderLayout.CENTER);
        centre(box, reveal(1, welcome), 14);

        JPanel status = UI.transparent(new FlowLayout(FlowLayout.CENTER, 10, 0));
        status.add(activePill);
        status.add(unitsPill);
        centre(box, reveal(2, status), 24);

        centre(box, reveal(3, mainCard()), 0);
        return box;
    }

    private Collapsible adminForm;
    private RoundButton adminToggle;

    /** One calm card: a big button for staff, and a quiet way in for the administrator. */
    private JPanel mainCard() {
        DoorCard card = new DoorCard(PRIMARY);
        card.add(strut(), 0);
        card.add(UI.bold("Ready for your shift?", 22, WHITE), 4);
        card.add(UI.label("Step straight in. No sign-in needed.", 14, MUTED), 18);

        RoundButton go = UI.withIcon(UI.primary("Let's go").large(), Icons.Kind.DASHBOARD);
        go.addActionListener(e -> { if (!busy) play(app::openStaff); });
        card.add(go, 18);

        JPanel divider = UI.transparent(new BorderLayout(12, 0));
        divider.add(rule(), BorderLayout.WEST);
        divider.add(UI.label("or", 12, MUTED), BorderLayout.CENTER);
        divider.add(rule(), BorderLayout.EAST);
        card.add(divider, 12);

        adminToggle = UI.withIcon(UI.subtle("I'm the administrator"), Icons.Kind.SHIELD);
        adminToggle.addActionListener(e -> toggleAdmin());
        card.add(adminToggle, 0);

        JPanel form = UI.transparent(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(14, 0, 0, 0));
        RoundButton signIn = UI.withIcon(UI.secondary("Sign in").large(), Icons.Kind.KEY);
        signIn.addActionListener(e -> attempt());
        username.addActionListener(e -> password.requestFocusInWindow());
        password.addActionListener(e -> attempt());
        card.addTo(form, UI.field("Username", username), 10);
        card.addTo(form, UI.field("Password", password), 4);
        card.addTo(form, error, 8);
        card.addTo(form, signIn, 8);
        card.addTo(form, UI.label("First time? Use admin / Admin@123", 12, MUTED), 0);
        adminForm = new Collapsible(form);
        card.add(adminForm, 0);
        card.finishHover();
        return card;
    }

    private static JComponent strut() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setName("strut");
        p.setPreferredSize(new Dimension(380, 0));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 0));
        return p;
    }

    private static JComponent rule() {
        JPanel r = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(EDGE_SOFT);
                g.fillRect(0, getHeight() / 2, getWidth(), 1);
            }
        };
        r.setOpaque(false);
        r.setPreferredSize(new Dimension(160, 12));
        return r;
    }

    private void toggleAdmin() {
        boolean open = !adminForm.isOpen();
        adminForm.setOpen(open);
        adminToggle.setText(open ? "Never mind, go back" : "I'm the administrator");
        if (open) SwingUtilities.invokeLater(username::requestFocusInWindow);
    }

    /** A section that slides open and closed. */
    private static class Collapsible extends JPanel {
        private final JComponent inner;
        private double open;
        private boolean wantOpen;
        private final Timer timer = new Timer(16, null);

        Collapsible(JComponent inner) {
            super(null);
            this.inner = inner;
            setOpaque(false);
            add(inner);
            timer.addActionListener(e -> {
                open += wantOpen ? 0.09 : -0.09;
                if (open >= 1 || open <= 0) { open = Math.max(0, Math.min(1, open)); timer.stop(); }
                revalidate();
                repaint();
            });
        }

        boolean isOpen() { return wantOpen; }
        void setOpen(boolean v) { wantOpen = v; timer.start(); }

        @Override public Dimension getPreferredSize() {
            return new Dimension(inner.getPreferredSize().width, (int) (inner.getPreferredSize().height * open));
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        @Override public void doLayout() { inner.setBounds(0, 0, getWidth(), inner.getPreferredSize().height); }
    }

    private Reveal reveal(int slot, JComponent inner) {
        Reveal r = new Reveal(inner);
        reveals[slot] = r;
        return r;
    }

    private static String greeting() {
        int h = LocalTime.now().getHour();
        return h < 12 ? "Good morning" : h < 17 ? "Good afternoon" : "Good evening";
    }

    /** Fades its content in while sliding it up a little. */
    private static class Reveal extends JPanel {
        private double progress;

        Reveal(JComponent inner) {
            super(new BorderLayout());
            setOpaque(false);
            add(inner, BorderLayout.CENTER);
        }

        void setProgress(double p) { progress = Math.max(0, Math.min(1, p)); }

        // follow the content's height, so a card that grows (the admin form) is not cut off
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

        @Override
        public void paint(Graphics g) {
            if (progress >= 1) { super.paint(g); return; }
            double e = 1 - Math.pow(1 - progress, 3);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setComposite(AlphaComposite.SrcOver.derive((float) e));
            g2.translate(0, (1 - e) * 34);
            super.paint(g2);
            g2.dispose();
        }
    }

    private static void centre(JPanel box, JComponent c, int gapAfter) {
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        box.add(c);
        if (gapAfter > 0) box.add(Box.createVerticalStrut(gapAfter));
    }

    private static JLabel badge(Icons.Kind kind, Color a, Color b) {
        JLabel l = new JLabel(Icons.of(kind, 30, WHITE)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, a, getWidth(), getHeight(), b));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setHorizontalAlignment(JLabel.CENTER);
        l.setPreferredSize(new Dimension(58, 58));
        l.setMaximumSize(new Dimension(58, 58));
        return l;
    }

    private static JPanel point(String text) {
        JPanel row = UI.transparent(new BorderLayout(10, 0));
        row.add(new JLabel(Icons.of(Icons.Kind.CHECK, 16, SUCCESS)), BorderLayout.WEST);
        row.add(UI.label(text, 14, WHITE), BorderLayout.CENTER);
        return row;
    }

    /** One of the two doors: lifts its outline when the mouse is over it. */
    private static class DoorCard extends RoundedPanel {
        private final Color glow;

        DoorCard(Color glow) {
            super(null, 28, new Color(27, 30, 38, 235), EDGE_SOFT, 26);
            this.glow = glow;
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        void add(JComponent c, int gapAfter) {
            addTo(this, c, gapAfter);
        }

        void addTo(JPanel target, JComponent c, int gapAfter) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            if (!(c instanceof Collapsible) && !(c instanceof JLabel && c.getMaximumSize().width == 58)
                    && !(c.getName() != null && c.getName().equals("strut")))
                c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
            target.add(c);
            if (gapAfter > 0) target.add(Box.createVerticalStrut(gapAfter));
        }

        void glue() { super.add(Box.createVerticalGlue()); }

        void finishHover() {
            MouseAdapter hover = new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { setOutline(glow); }
                @Override public void mouseExited(MouseEvent e) {
                    Point p = SwingUtilities.convertPoint((Component) e.getSource(), e.getPoint(), DoorCard.this);
                    if (!contains(p)) setOutline(EDGE_SOFT);
                }
            };
            attach(this, hover);
        }

        private static void attach(Container c, MouseAdapter l) {
            c.addMouseListener(l);
            for (Component child : c.getComponents()) {
                if (child instanceof Container) attach((Container) child, l);
                else child.addMouseListener(l);
            }
        }
    }

    // --------------------------------------------------------------- painting

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        g2.setPaint(new GradientPaint(0, 0, new Color(46, 12, 14), w, h, new Color(10, 11, 15)));
        g2.fillRect(0, 0, w, h);

        double t = (System.nanoTime() - start) / 1e9;
        glow(g2, w * 0.18f + (float) Math.sin(t * 0.5) * 40, h * 0.9f, Math.max(w, h) * 0.55f, new Color(255, 90, 30, 70));
        glow(g2, w * 0.85f, h * 0.15f + (float) Math.cos(t * 0.4) * 30, Math.max(w, h) * 0.45f, new Color(60, 110, 255, 40));

        for (int i = 0; i < EMBERS; i++) {
            float life = 1f - Math.max(0f, Math.min(1f, ey[i]));
            int alpha = (int) (20 + 150 * life * (0.6 + 0.4 * Math.sin(t * 2 + i)));
            g2.setColor(new Color(255, 150 + (i * 7) % 80, 40, Math.max(0, Math.min(255, alpha))));
            float s = es[i];
            g2.fillOval((int) (ex[i] * w), (int) (ey[i] * h), (int) s, (int) s);
        }
        drawScene(g2, w, h, t);
        g2.dispose();
    }

    // ------------------------------------------------------ fire and firefighter

    /** The firefighter runs in, waves, puts the fire out, and then {@code after} runs. */
    private void play(Runnable after) {
        busy = true;
        afterSequence = after;
        seqStart = System.nanoTime();
        fireAtSpray = fireShown;
        drops.clear();
        smoke.clear();
    }

    private double seqTime() { return (System.nanoTime() - seqStart) / 1e9; }

    private void stepSequence() {
        // water drops and smoke always move, even after the sequence
        for (int i = drops.size() - 1; i >= 0; i--) {
            double[] d = drops.get(i);
            d[0] += d[2]; d[1] += d[3]; d[3] += 0.22; d[4] -= 1;
            if (d[4] <= 0) drops.remove(i);
        }
        for (int i = smoke.size() - 1; i >= 0; i--) {
            double[] p = smoke.get(i);
            p[1] -= 1.1; p[0] += Math.sin(p[1] * 0.05) * 0.5; p[2] += 0.35; p[3] -= 1;
            if (p[3] <= 0) smoke.remove(i);
        }
        if (!busy || afterSequence == null) return;
        double t = seqTime();
        if (t >= RUN + WAVE && t < RUN + WAVE + SPRAY) {
            double k = (t - RUN - WAVE) / SPRAY;
            fireTarget = fireShown = fireAtSpray * Math.max(0, 1 - k * k * 1.15);
            double[] n = nozzle(getWidth(), getHeight());
            double tx = getWidth() / 2.0 - 170 + Math.sin(t * 6) * 60, ty = getHeight() - 150 - fireAtSpray * 120;
            for (int i = 0; i < 5; i++) {
                double dx = tx - n[0], dy = ty - n[1];
                double flight = 34 + rnd.nextInt(8);
                drops.add(new double[]{n[0], n[1], dx / flight + rnd.nextGaussian() * 0.7,
                        dy / flight - 0.11 * flight + rnd.nextGaussian() * 0.7, 70});
            }
        } else if (t >= RUN + WAVE + SPRAY) {
            fireTarget = fireShown = 0;
            if (smoke.size() < 14 && rnd.nextInt(3) == 0) {
                smoke.add(new double[]{getWidth() / 2.0 - 260 + rnd.nextInt(320), getHeight() - 30, 14, 55});
            }
        }
        if (t >= RUN + WAVE + SPRAY + PAUSE) {
            Runnable r = afterSequence;
            afterSequence = null;
            busy = false;
            r.run();
        }
    }

    private double firefighterX(int w) {
        double home = Math.max(110, w / 2.0 - 400);
        double t = seqTime();
        double k = Math.min(1, t / RUN);
        return -90 + (home + 90) * (1 - Math.pow(1 - k, 2));
    }

    private double[] nozzle(int w, int h) {
        double s = 1.6;
        return new double[]{firefighterX(w) + 44 * s, h - 44 - 54 * s};
    }

    /** A sudden burst: a few extra sparks shoot up when the password is wrong. */
    private void flare() {
        for (int i = 0; i < EMBERS / 3; i++) { ex[i] = 0.3f + rnd.nextFloat() * 0.4f; ey[i] = 1f; }
    }

    private void drawScene(Graphics2D g2, int w, int h, double t) {
        drawFire(g2, w, h, t, fireShown);
        for (double[] p : smoke) {
            g2.setColor(new Color(170, 170, 180, (int) Math.max(0, Math.min(90, p[3] * 2))));
            g2.fillOval((int) (p[0] - p[2]), (int) (p[1] - p[2]), (int) (p[2] * 2), (int) (p[2] * 2));
        }
        if (busy) drawFirefighter(g2, w, h);
        for (double[] d : drops) {
            g2.setColor(new Color(150, 215, 255, (int) Math.min(190, d[4] * 4)));
            int r = 3 + (int) (d[4] % 3);
            g2.fillOval((int) d[0] - r, (int) d[1] - r, r * 2, r * 2);
        }
    }

    private static void drawFire(Graphics2D g2, int w, int h, double t, double level) {
        if (level <= 0.01) return;
        double H = h * (0.10 + 0.52 * level);
        double cx = w / 2.0, span = Math.min(w * 0.92, 980);
        // glow
        float gr = (float) (H * 1.5 + 80);
        g2.setPaint(new RadialGradientPaint((float) cx, (float) (h - H * 0.3), gr, new float[]{0f, 1f},
                new Color[]{new Color(255, 110, 20, (int) (40 + 90 * level)), new Color(255, 110, 20, 0)}));
        g2.fillRect(0, 0, w, h);

        int n = 30;
        Color[] layer = {new Color(205, 40, 25, 210), new Color(255, 120, 20, 215), new Color(255, 215, 70, 225)};
        double[] size = {1.0, 0.72, 0.42};
        for (int l = 0; l < 3; l++) {
            g2.setColor(layer[l]);
            for (int i = 0; i < n; i++) {
                double u = (i / (double) (n - 1)) * 2 - 1;
                double env = Math.pow(Math.max(0, 1 - u * u), 1.15);
                double flick = 0.62 + 0.38 * Math.sin(t * (6 + i % 5) + i * 1.9 + l);
                double th = H * env * flick * size[l] + 10;
                double x = cx + u * span / 2;
                double wd = span / n * 1.7 * (0.55 + 0.45 * size[l]);
                double sway = Math.sin(t * 3.1 + i * 0.8) * wd * 0.6;
                Path2D.Double p = new Path2D.Double();
                p.moveTo(x - wd, h + 4);
                p.quadTo(x - wd * 0.25, h - th * 0.55, x + sway, h - th);
                p.quadTo(x + wd * 0.25, h - th * 0.55, x + wd, h + 4);
                p.closePath();
                g2.fill(p);
            }
        }
    }

    private void drawFirefighter(Graphics2D g2, int w, int h) {
        double t = seqTime();
        double s = 1.6, gy = h - 44;
        double x = firefighterX(w);
        boolean running = t < RUN, waving = t >= RUN && t < RUN + WAVE, spraying = t >= RUN + WAVE && t < RUN + WAVE + SPRAY;
        double step = t * 14;
        java.awt.geom.AffineTransform old = g2.getTransform();
        g2.translate(x, gy + (running ? -Math.abs(Math.sin(step)) * 4 : 0));
        g2.scale(s, s);
        BasicStroke thick = new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        BasicStroke arm = new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

        // hose (drawn first, behind)
        g2.setTransform(old);
        g2.setColor(new Color(190, 140, 40));
        g2.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D.Double hose = new Path2D.Double();
        hose.moveTo(x + 6, gy - 8);
        hose.curveTo(x - 80, gy + 6, x - 120, gy - 14, -30, gy - 4);
        g2.draw(hose);
        g2.translate(x, gy + (running ? -Math.abs(Math.sin(step)) * 4 : 0));
        g2.scale(s, s);

        // legs
        double swing = running ? Math.sin(step) * 0.7 : 0;
        g2.setStroke(thick);
        for (int side = -1; side <= 1; side += 2) {
            double a = swing * side;
            double fx = Math.sin(a) * 16, fy = -Math.abs(Math.cos(a)) * 2;
            g2.setColor(new Color(40, 48, 70));
            g2.drawLine(side * 5, -32, (int) (side * 5 + fx), (int) (-6 + fy));
            g2.setColor(new Color(20, 20, 24));
            g2.fillRoundRect((int) (side * 5 + fx) - 6, (int) (-9 + fy), 15, 9, 5, 5);
        }
        // coat
        g2.setColor(new Color(236, 190, 40));
        g2.fill(new RoundRectangle2D.Double(-13, -68, 26, 38, 10, 10));
        g2.setColor(new Color(230, 232, 238));
        g2.fillRect(-13, -50, 26, 4);
        g2.fillRect(-13, -40, 26, 3);

        // back arm
        g2.setStroke(arm);
        g2.setColor(new Color(236, 190, 40));
        double back = running ? -Math.sin(step) * 0.8 : 0.15;
        g2.drawLine(-9, -62, (int) (-9 + Math.sin(back) * 16), (int) (-62 + Math.cos(back) * 20));

        // front arm: wave, hose, or run
        if (waving) {
            double a = Math.sin((t - RUN) * 12) * 0.35;
            int hx = (int) (16 + Math.sin(a) * 10), hy = (int) (-92 + Math.abs(Math.cos(a)) * 2);
            g2.drawLine(9, -62, hx, hy);
            g2.setColor(new Color(60, 60, 66));
            g2.fillOval(hx - 4, hy - 4, 9, 9);
        } else if (spraying) {
            g2.drawLine(9, -62, 30, -54);
            g2.setColor(new Color(60, 60, 66));
            g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(26, -54, 46, -54);
            g2.setColor(new Color(190, 140, 40));
            g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(12, -52, 26, -54);
        } else {
            double a = running ? Math.sin(step) * 0.8 : 0.15;
            g2.drawLine(9, -62, (int) (9 + Math.sin(a) * 16), (int) (-62 + Math.cos(a) * 20));
        }

        // head and helmet
        g2.setColor(new Color(224, 172, 132));
        g2.fillOval(-9, -88, 18, 19);
        g2.setColor(new Color(40, 30, 28));
        g2.fillOval(1, -81, 3, 3);                                  // eye
        g2.setColor(new Color(40, 30, 28));
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawArc(-1, -79, 9, 6, 200, 140);                        // smile
        g2.setColor(new Color(205, 40, 38));
        g2.fillArc(-12, -102, 24, 24, 0, 180);                       // helmet dome
        g2.fillRoundRect(-14, -91, 28, 4, 4, 4);                    // brim
        g2.setColor(new Color(255, 215, 70));
        g2.fillRoundRect(-3, -99, 6, 7, 3, 3);                      // badge

        g2.setTransform(old);

        // speech bubble
        String say = t < RUN ? "On my way!" : t < RUN + WAVE ? "Hi! Hang on, I've got this." :
                t < RUN + WAVE + SPRAY ? "Stand back!" : "All clear, welcome in!";
        g2.setFont(font(Font.BOLD, 14));
        java.awt.FontMetrics fm = g2.getFontMetrics();
        int bw = fm.stringWidth(say) + 24, bh = 30;
        int bx = (int) x - 10, by = (int) (gy - 62 * s - 66);
        g2.setColor(new Color(245, 246, 250));
        g2.fillRoundRect(bx, by, bw, bh, 16, 16);
        g2.fillPolygon(new int[]{bx + 14, bx + 30, bx + 16}, new int[]{by + bh - 1, by + bh - 1, by + bh + 12}, 3);
        g2.setColor(new Color(30, 32, 40));
        g2.drawString(say, bx + 12, by + 20);
    }

    private static void glow(Graphics2D g2, float cx, float cy, float r, Color c) {
        g2.setPaint(new RadialGradientPaint(cx, cy, r, new float[]{0f, 1f},
                new Color[]{c, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
        g2.fillRect(0, 0, 4000, 4000);
    }

    // ----------------------------------------------------------------- status

    private void refreshStatus() {
        if (app.incidents() == null) return;
        int active = app.incidents().active().size();
        int free = 0, total = 0;
        for (Unit u : app.incidents().units()) { total++; if (u.isAvailable()) free++; }
        activePill.set(active == 0 ? "All quiet right now" : active + (active == 1 ? " incident needs" : " incidents need") + " attention",
                active == 0 ? SUCCESS : DANGER);
        unitsPill.set(free + " of " + total + " vehicles ready", free == 0 ? DANGER : BLUE);
    }

    // ------------------------------------------------------------------ login

    private void attempt() {
        if (busy) return;
        String user = username.getText().trim();
        char[] pw = password.getPassword();
        try {
            if (user.isEmpty() || pw.length == 0) {
                showError("Please type your username and password.");
                return;
            }
            AuthService.LoginResult r = app.auth().login(user, pw);
            switch (r.status) {
                case SUCCESS:
                    showError(" ");
                    password.setText("");
                    final com.fireservice.model.User signedIn = r.user;
                    play(() -> app.login(signedIn));
                    break;
                case DISABLED:
                    showError("This account is switched off. Please speak to your administrator.");
                    password.setText("");
                    break;
                case LOCKED:
                    showError("Phew, let's let things cool down. Please wait " + r.secondsLocked + " seconds and try again.");
                    password.setText("");
                    break;
                default:
                    fireTarget = Math.min(1.0, fireTarget + 0.16);
                    flare();
                    showError(r.attemptsLeft <= 1
                            ? "The fire is roaring! Just 1 attempt left before a short pause."
                            : "Whoa, it's getting hotter! That doesn't match. " + r.attemptsLeft + " attempts left.");
                    password.setText("");
                    password.requestFocusInWindow();
            }
        } finally {
            Arrays.fill(pw, '\0');
        }
    }

    private void showError(String message) {
        error.setText(message.isBlank() ? " " : UI.wrapHtml(message, 320));
        error.setMaximumSize(new Dimension(Integer.MAX_VALUE, error.getPreferredSize().height));
        error.revalidate();
    }

    void reset() {
        busy = false;
        fireTarget = fireShown = BASE_FIRE;
        drops.clear();
        smoke.clear();
        username.setText("");
        password.setText("");
        showError(" ");
        if (adminForm != null && adminForm.isOpen()) toggleAdmin();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        refreshStatus();
        introStart = System.nanoTime();
        animation.start();
        statusTimer.start();
    }

    @Override
    public void removeNotify() {
        animation.stop();
        statusTimer.stop();
        super.removeNotify();
    }
}
