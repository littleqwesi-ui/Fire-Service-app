package com.fireservice.ui;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import java.awt.BorderLayout;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Rectangle;

/**
 * Lets a page fill the window when there is room, and scroll vertically
 * (never sideways) when the window is too short.
 */
class PageWrapper extends JPanel implements Scrollable {
    PageWrapper(JComponent page) {
        super(new BorderLayout());
        setBackground(Theme.BG);
        add(page, BorderLayout.CENTER);
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) { return 18; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) { return 160; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        Container parent = getParent();
        return parent instanceof JViewport && parent.getHeight() > getPreferredSize().height;
    }
}
