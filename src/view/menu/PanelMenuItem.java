package view.menu;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.SwingConstants;

public class PanelMenuItem extends JButton {

    private static final Color SIDEBAR = new Color(238, 243, 255);
    private static final Color HOVER = new Color(228, 236, 250);
    private static final Color ACTIVE = new Color(220, 231, 250);
    private static final Color TEXT = new Color(45, 57, 75);
    private static final Color PRIMARY = new Color(13, 55, 125);

    private boolean active;
    private boolean compact;

    public PanelMenuItem(String text, Runnable action) {
        super(text);
        setFont(new Font("Segoe UI", Font.PLAIN, 13));
        setForeground(TEXT);
        setHorizontalAlignment(SwingConstants.LEFT);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(true);
        setBackground(SIDEBAR);
        setBorder(BorderFactory.createEmptyBorder(7, 15, 7, 8));
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setToolTipText(text);

        addActionListener(e -> action.run());
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (!active) {
                    setBackground(HOVER);
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                setBackground(active ? ACTIVE : SIDEBAR);
            }
        });
        updateDensity();
    }

    public void setCompactMode(boolean compact) {
        this.compact = compact;
        updateDensity();
    }

    public void setActive(boolean active) {
        this.active = active;
        setBackground(active ? ACTIVE : SIDEBAR);
        setForeground(active ? PRIMARY : TEXT);
        setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, compact ? 12 : 13));
    }

    private void updateDensity() {
        int height = compact ? 27 : 33;
        setPreferredSize(new java.awt.Dimension(210, height));
        setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, height));
        setBorder(BorderFactory.createEmptyBorder(
            compact ? 4 : 7, 15, compact ? 4 : 7, 8
        ));
        setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, compact ? 12 : 13));
    }
}