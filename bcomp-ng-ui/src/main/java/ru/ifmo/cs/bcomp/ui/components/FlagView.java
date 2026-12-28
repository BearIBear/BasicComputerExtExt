package ru.ifmo.cs.bcomp.ui.components;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static ru.ifmo.cs.bcomp.ui.components.DisplayStyles.*;

public class FlagView extends JComponent  {
    JLabel title;

    private int x, y, wight, height;
    private volatile boolean active;
    private final AtomicBoolean updatePending = new AtomicBoolean(false);
    private volatile boolean latestActive = false;

    public FlagView(int x, int y, int wigth, int height) {
        this.x = x;
        this.y = y;
        this.wight = wigth;
        this.height = height;

        title = new JLabel("", JLabel.CENTER);
        title.setFont(FONT_COURIER_BOLD_21);
        title.setBounds(0, 0, wigth, height);
        add(title);
        setBounds(x, y, wigth, height);
    }

    public void setTitle(String title) {
        if (this.title != null)
            remove(this.title);
        this.title = new JLabel(title, JLabel.CENTER);
        this.title.setFont(FONT_COURIER_BOLD_21);
        this.title.setBounds(0, 0, wight, height);
        this.title.setForeground(COLOR_TEXT);
        add(this.title);
        DisplayStyles.addThemeChangeListener(() -> {
            this.title.setForeground(COLOR_TEXT);
            setBackground(active ? COLOR_TITLE : COLOR_VALUE);
            repaint();
        });
    }

    public void setActive(final boolean active) {
        this.latestActive = active;
        if (updatePending.compareAndSet(false, true)) {
            SwingUtilities.invokeLater(() -> {
                updatePending.set(false);
                this.active = latestActive;
                setBackground(this.active ? COLOR_TITLE : COLOR_VALUE);
                repaint();
            });
        }
    }

    public boolean isActive() {
        return active;
    }

    @Override
    public void paintComponent(Graphics g) {
        g.setColor(active ? COLOR_TITLE : COLOR_VALUE);
        g.fillRect(0, 0, wight, height);
        g.setColor(active ? Color.RED : COLOR_TEXT);
        g.drawRect(0, 0, wight - 1, height - 1);
    }
}
