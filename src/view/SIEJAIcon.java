package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import javax.swing.Icon;

/** Ikon vektor sederhana untuk sidebar dan kartu dashboard SIEJA. */
public final class SIEJAIcon implements Icon {
    private final String type;
    private final Color color;
    private final int size;

    public SIEJAIcon(String type, Color color, int size) {
        this.type = type;
        this.color = color;
        this.size = size;
    }

    @Override public int getIconWidth() { return size; }
    @Override public int getIconHeight() { return size; }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(x, y);
        g2.scale(size / 24.0, size / 24.0);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        switch (type) {
            case "graduation":
                Path2D cap = new Path2D.Double();
                cap.moveTo(2, 9); cap.lineTo(12, 3); cap.lineTo(22, 9); cap.lineTo(12, 15); cap.closePath();
                g2.draw(cap);
                g2.drawArc(6, 11, 12, 9, 180, 180);
                g2.drawLine(21, 9, 21, 17);
                g2.drawOval(19, 17, 4, 4);
                break;
            case "folder":
                g2.drawLine(2, 6, 8, 6); g2.drawLine(8, 6, 10, 8);
                g2.drawRoundRect(2, 7, 20, 13, 2, 2);
                break;
            case "calendar":
                g2.drawRoundRect(3, 4, 18, 17, 2, 2);
                g2.drawLine(3, 9, 21, 9); g2.drawLine(8, 2, 8, 6); g2.drawLine(16, 2, 16, 6);
                g2.drawLine(8, 13, 8, 13); g2.drawLine(13, 13, 13, 13); g2.drawLine(17, 13, 17, 13);
                break;
            case "clipboard":
                g2.drawRoundRect(4, 4, 16, 18, 2, 2);
                g2.drawRoundRect(8, 2, 8, 5, 2, 2);
                g2.drawLine(8, 11, 16, 11); g2.drawLine(8, 15, 16, 15);
                break;
            case "printer":
                g2.drawRect(6, 2, 12, 6);
                g2.drawRoundRect(3, 7, 18, 10, 2, 2);
                g2.drawRect(6, 14, 12, 8);
                break;
            case "users":
                g2.drawOval(4, 3, 6, 6); g2.drawOval(14, 4, 5, 5);
                g2.drawArc(1, 10, 13, 12, 0, 180); g2.drawArc(11, 11, 11, 10, 0, 180);
                break;
            case "teacher":
                g2.drawOval(8, 2, 8, 8); g2.drawArc(4, 11, 16, 12, 0, 180);
                g2.drawLine(12, 11, 12, 21);
                break;
            case "classroom":
                g2.drawRect(4, 2, 16, 20); g2.drawLine(12, 2, 12, 22); g2.drawLine(4, 9, 20, 9);
                break;
            case "book":
                Path2D left = new Path2D.Double();
                left.moveTo(2, 4); left.lineTo(10, 5); left.lineTo(12, 7); left.lineTo(12, 21); left.lineTo(10, 19); left.lineTo(2, 18); left.closePath();
                g2.draw(left);
                Path2D right = new Path2D.Double();
                right.moveTo(12, 7); right.lineTo(14, 5); right.lineTo(22, 4); right.lineTo(22, 18); right.lineTo(14, 19); right.lineTo(12, 21); right.closePath();
                g2.draw(right);
                break;
            default:
                g2.drawOval(4, 4, 16, 16);
        }
        g2.dispose();
    }
}