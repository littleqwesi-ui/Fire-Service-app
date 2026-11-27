package com.fireservice.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicSpinnerUI;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;
import javax.swing.DefaultListCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;

import static com.fireservice.ui.Theme.*;

/** Small factory methods so every screen builds components the same way. */
public final class UI {
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", java.util.Locale.ENGLISH);

    private UI() {}

    // ------------------------------------------------------------------ text

    public static JLabel label(String text, int size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.PLAIN, size));
        l.setForeground(color);
        return l;
    }

    public static JLabel bold(String text, int size, Color color) {
        JLabel l = label(text, size, color);
        l.setFont(font(Font.BOLD, size));
        return l;
    }

    /** A label whose text wraps at roughly the given width. */
    public static JLabel paragraph(String text, int width, int size, Color color) {
        return label(wrapHtml(text, width), size, color);
    }

    public static String wrapHtml(String text, int width) {
        int cssWidth = (int) Math.round(width / htmlScale());
        return "<html><div style='width:" + cssWidth + "px'>" + escape(text) + "</div></html>";
    }

    private static double htmlScale = -1;

    /**
     * Swing enlarges HTML widths depending on the screen resolution (about 1.3x on a
     * typical monitor, more with Windows display scaling). Measure it once so text
     * wraps at the width we actually asked for on every computer.
     */
    private static double htmlScale() {
        if (htmlScale < 0) {
            int w = new JLabel("<html><div style='width:200px'>x</div></html>").getPreferredSize().width;
            htmlScale = w > 0 ? w / 200.0 : 1.0;
        }
        return htmlScale;
    }

    /** Escapes user text so it can never be interpreted as HTML by Swing. */
    public static String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }

    // ---------------------------------------------------------------- layout

    public static JPanel transparent(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    /** Big page title with a muted subtitle underneath. */
    public static JPanel pageHeader(String title, String subtitle) {
        JPanel p = transparent(new BorderLayout(0, 6));
        p.add(bold(title, 30, WHITE), BorderLayout.NORTH);
        p.add(label(subtitle, 15, MUTED), BorderLayout.CENTER);
        p.setBorder(new EmptyBorder(0, 0, 20, 0));
        return p;
    }

    /** Caption above an input. */
    public static JPanel field(String caption, JComponent input) {
        JPanel p = transparent(new BorderLayout(0, 6));
        p.add(bold(caption, 13, MUTED), BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }

    public static JScrollPane scroll(JComponent view, Color background) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(background);
        sp.setBackground(background);
        darkScrollBars(sp);
        return sp;
    }

    public static void darkScrollBars(JScrollPane sp) {
        sp.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new DarkScrollBarUI());
        sp.getVerticalScrollBar().setPreferredSize(new java.awt.Dimension(12, 0));
        sp.getHorizontalScrollBar().setPreferredSize(new java.awt.Dimension(0, 12));
        sp.getVerticalScrollBar().setUnitIncrement(18);
    }

    // --------------------------------------------------------------- buttons

    public static RoundButton primary(String text) {
        return new RoundButton(text, PRIMARY, WHITE, null);
    }

    public static RoundButton secondary(String text) {
        return new RoundButton(text, BG, WHITE, OUTLINE);
    }

    public static RoundButton subtle(String text) {
        return new RoundButton(text, PANEL, WHITE, EDGE_SOFT);
    }

    // ---------------------------------------------------------------- inputs

    public static JTextField textField(int maxLength) {
        JTextField f = new JTextField();
        styleInput(f);
        limit(f, maxLength);
        return f;
    }

    public static JPasswordField passwordField() {
        JPasswordField f = new JPasswordField();
        styleInput(f);
        limit(f, 64);
        return f;
    }

    private static void styleInput(JTextField f) {
        f.setBackground(INPUT);
        f.setForeground(WHITE);
        f.setCaretColor(ACCENT);
        f.setDisabledTextColor(MUTED);
        f.setSelectionColor(PRIMARY);
        f.setSelectedTextColor(WHITE);
        f.setFont(font(Font.PLAIN, 15));
        Border normal = inputBorder(EDGE_SOFT);
        Border focused = inputBorder(ACCENT);
        f.setBorder(normal);
        f.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { f.setBorder(focused); }
            @Override public void focusLost(FocusEvent e) { f.setBorder(normal); }
        });
    }

    private static Border inputBorder(Color line) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(line, 1), new EmptyBorder(9, 11, 9, 11));
    }

    public static JTextArea textArea(int rows, int maxLength) {
        JTextArea a = new JTextArea(rows, 20);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBackground(INPUT);
        a.setForeground(WHITE);
        a.setCaretColor(ACCENT);
        a.setDisabledTextColor(MUTED);
        a.setSelectionColor(PRIMARY);
        a.setSelectedTextColor(WHITE);
        a.setFont(font(Font.PLAIN, 15));
        a.setBorder(new EmptyBorder(9, 11, 9, 11));
        limit(a, maxLength);
        return a;
    }

    /** Puts a text area in a scroll pane whose outline lights up when the area has focus. */
    public static JScrollPane areaScroll(JTextArea area) {
        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(BorderFactory.createLineBorder(EDGE_SOFT));
        sp.getViewport().setBackground(INPUT);
        sp.setBackground(INPUT);
        darkScrollBars(sp);
        area.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { sp.setBorder(BorderFactory.createLineBorder(ACCENT)); }
            @Override public void focusLost(FocusEvent e) { sp.setBorder(BorderFactory.createLineBorder(EDGE_SOFT)); }
        });
        return sp;
    }

    /** Stops the user typing or pasting more than {@code max} characters. */
    public static void limit(JTextComponent c, int max) {
        if (!(c.getDocument() instanceof AbstractDocument)) return;
        ((AbstractDocument) c.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr) throws BadLocationException {
                replace(fb, offset, 0, text, attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs) throws BadLocationException {
                if (text == null) text = "";
                int room = max - (fb.getDocument().getLength() - length);
                if (room <= 0) return;
                if (text.length() > room) text = text.substring(0, room);
                super.replace(fb, offset, length, text, attrs);
            }
        });
    }

    public static <T> JComboBox<T> combo(T[] items) {
        JComboBox<T> c = new JComboBox<>(items);
        c.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                BasicArrowButton b = new BasicArrowButton(SwingConstants.SOUTH, INPUT, INPUT, ACCENT, INPUT);
                b.setBorder(new EmptyBorder(0, 4, 0, 8));
                return b;
            }

            /** Always paint the chosen value in the theme colours (Swing would turn it grey or blue). */
            @Override
            public void paintCurrentValue(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
                javax.swing.ListCellRenderer<Object> r = comboBox.getRenderer();
                Component comp = r.getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
                comp.setBackground(INPUT);
                comp.setForeground(comboBox.isEnabled() ? WHITE : MUTED);
                comp.setFont(comboBox.getFont());
                currentValuePane.paintComponent(g, comp, comboBox, bounds.x, bounds.y, bounds.width, bounds.height, false);
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
                g.setColor(INPUT);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
        });
        c.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { c.setBorder(BorderFactory.createLineBorder(ACCENT)); }
            @Override public void focusLost(FocusEvent e) { c.setBorder(BorderFactory.createLineBorder(EDGE_SOFT)); }
        });
        c.setBackground(INPUT);
        c.setForeground(WHITE);
        c.setFont(font(Font.PLAIN, 15));
        c.setBorder(BorderFactory.createLineBorder(EDGE_SOFT));
        c.setMaximumRowCount(12);
        c.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setBorder(new EmptyBorder(8, 11, 8, 11));
                setBackground(selected && index >= 0 ? PRIMARY : INPUT);
                setForeground(WHITE);
                return this;
            }
        });
        return c;
    }

    /** Date-and-time picker; use the arrow keys or arrows to change the part under the cursor. */
    public static JSpinner dateTimeSpinner() {
        JSpinner s = new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.MINUTE));
        s.setUI(new BasicSpinnerUI() {
            @Override
            protected Component createNextButton() {
                Component b = arrow(SwingConstants.NORTH);
                b.setName("Spinner.nextButton");
                installNextButtonListeners(b);
                return b;
            }

            @Override
            protected Component createPreviousButton() {
                Component b = arrow(SwingConstants.SOUTH);
                b.setName("Spinner.previousButton");
                installPreviousButtonListeners(b);
                return b;
            }
        });
        s.setEditor(new JSpinner.DateEditor(s, "dd MMM yyyy   HH:mm"));
        JFormattedTextField tf = ((JSpinner.DefaultEditor) s.getEditor()).getTextField();
        tf.setBackground(INPUT);
        tf.setForeground(WHITE);
        tf.setCaretColor(ACCENT);
        tf.setFont(font(Font.PLAIN, 15));
        tf.setBorder(new EmptyBorder(9, 11, 9, 11));
        tf.setHorizontalAlignment(SwingConstants.LEFT);
        s.setBorder(BorderFactory.createLineBorder(EDGE_SOFT));
        s.setBackground(INPUT);
        return s;
    }

    private static JButton arrow(int direction) {
        BasicArrowButton b = new BasicArrowButton(direction, INPUT, INPUT, ACCENT, INPUT) {
            @Override public java.awt.Dimension getPreferredSize() { return new java.awt.Dimension(26, 18); }
        };
        b.setBorder(new EmptyBorder(0, 6, 0, 6));
        return b;
    }

    // ----------------------------------------------------------------- tables

    /** Dark, striped, easy-to-read table. Colour a column by returning a Color from {@code colorFor}. */
    public static void styleTable(javax.swing.JTable table, java.util.function.BiFunction<Integer, Integer, Color> colorFor) {
        table.setBackground(PANEL);
        table.setForeground(WHITE);
        table.setSelectionBackground(PRIMARY);
        table.setSelectionForeground(WHITE);
        table.setGridColor(EDGE_SOFT);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new java.awt.Dimension(0, 1));
        table.setRowHeight(34);
        table.setFont(font(Font.PLAIN, 14));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);

        javax.swing.table.JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new java.awt.Dimension(0, 38));
        header.setDefaultRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(javax.swing.JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                setBackground(BG);
                setForeground(ACCENT);
                setFont(font(Font.BOLD, 12));
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, EDGE), new EmptyBorder(0, 10, 0, 10)));
                return this;
            }
        });

        javax.swing.table.DefaultTableCellRenderer cells = new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(javax.swing.JTable t, Object v, boolean sel, boolean f, int row, int col) {
                Object shown = v instanceof java.time.LocalDateTime ? ((java.time.LocalDateTime) v).format(DATE_TIME) : v;
                super.getTableCellRendererComponent(t, shown, sel, false, row, col);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                setFont(font(Font.PLAIN, 14));
                if (!sel) {
                    setBackground(row % 2 == 0 ? PANEL : PANEL_ALT);
                    setForeground(WHITE);
                }
                Color special = colorFor == null ? null : colorFor.apply(t.convertRowIndexToModel(row), t.convertColumnIndexToModel(col));
                if (special != null) {
                    setFont(font(Font.BOLD, 13));
                    if (!sel) setForeground(special);
                }
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, cells);
        table.setDefaultRenderer(java.time.LocalDateTime.class, cells);
        table.setDefaultRenderer(Integer.class, cells);
        table.setDefaultRenderer(Long.class, cells);
    }

    public static JScrollPane tableScroll(javax.swing.JTable table) {
        JScrollPane sp = scroll(table, PANEL);
        sp.setBorder(BorderFactory.createLineBorder(EDGE_SOFT));
        return sp;
    }

    public static RoundButton withIcon(RoundButton b, Icons.Kind kind) {
        b.setIcon(Icons.of(kind, 18, b.getForeground()));
        return b;
    }

    // ----------------------------------------------------------------- badges

    /** Small rounded coloured badge, e.g. a status or severity. */
    public static class Pill extends JLabel {
        private Color color = ACCENT;

        public Pill() {
            setFont(font(Font.BOLD, 12));
            setBorder(new EmptyBorder(5, 12, 5, 12));
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        public Pill(String text, Color color) {
            this();
            set(text, color);
        }

        public void set(String text, Color color) {
            this.color = color;
            setForeground(color);
            setText(text.toUpperCase());
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 38));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.setColor(color);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // --------------------------------------------------------------- dialogs

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Fire Service IRS", JOptionPane.ERROR_MESSAGE);
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Fire Service IRS", JOptionPane.INFORMATION_MESSAGE);
    }
}
