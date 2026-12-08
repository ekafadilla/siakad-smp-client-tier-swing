package view.menu;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;

/**
 * Tombol hamburger untuk navigasi responsif SIEJA.
 */
public class HamburgerButton extends JButton {

    private static final Color PRIMARY = new Color(13, 55, 125);
    private static final Color HOVER = new Color(238, 243, 255);

    public HamburgerButton() {
        super("\u2630");

        setFont(new Font("Segoe UI Symbol", Font.PLAIN, 23));
        setForeground(PRIMARY);
        setBackground(Color.WHITE);

        setPreferredSize(new Dimension(40, 36));
        setMinimumSize(new Dimension(40, 36));
        setMaximumSize(new Dimension(40, 36));

        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(true);
        setOpaque(true);

        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setToolTipText("Buka atau tutup menu navigasi");
        getAccessibleContext().setAccessibleDescription(
            "Tombol untuk membuka dan menutup navigasi SIEJA"
        );

        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                setBackground(HOVER);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                setBackground(Color.WHITE);
            }
        });
    }
}