package view.component;

import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.function.IntConsumer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Kontrol halaman sederhana: Sebelumnya | Halaman x dari y | Berikutnya. */
public class PagerBar extends JPanel {

    private final JButton previous = new JButton("< Sebelumnya");
    private final JButton next = new JButton("Berikutnya >");
    private final JLabel info = new JLabel("Halaman 1 dari 1");

    private int page = 1;
    private int totalPages = 1;
    private boolean busy = false;
    private IntConsumer onPageChange = p -> { };

    public PagerBar() {
        super(new FlowLayout(FlowLayout.CENTER, 8, 0));
        setOpaque(false);

        Font font = new Font("Segoe UI", Font.PLAIN, 12);

        for (JButton b : new JButton[]{previous, next}) {
            b.setFont(font);
            b.setFocusable(false);
        }

        info.setFont(font);
        info.setForeground(new Color(70, 82, 100));

        previous.addActionListener(e -> {
            if (page > 1) {
                onPageChange.accept(page - 1);
            }
        });

        next.addActionListener(e -> {
            if (page < totalPages) {
                onPageChange.accept(page + 1);
            }
        });

        add(previous);
        add(info);
        add(next);

        refresh();
    }

    public void setOnPageChange(IntConsumer listener) {
        this.onPageChange = listener == null ? p -> { } : listener;
    }

    public void update(int page, int totalPages) {
        this.page = Math.max(1, page);
        this.totalPages = Math.max(1, totalPages);
        refresh();
    }

    public void setBusy(boolean busy) {
        this.busy = busy;
        refresh();
    }

    private void refresh() {
        info.setText("Halaman " + page + " dari " + totalPages);
        previous.setEnabled(!busy && page > 1);
        next.setEnabled(!busy && page < totalPages);
    }
}
