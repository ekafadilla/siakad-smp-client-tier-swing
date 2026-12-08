package view.modul.dashboard;

import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import view.SIEJAIcon;

public class DashboardPanel extends JPanel implements Scrollable {

    private static final Color PRIMARY = new Color(13, 55, 125);
    private static final Color TEXT = new Color(45, 57, 75);
    private static final Color MUTED = new Color(105, 115, 130);
    private static final Color BORDER = new Color(205, 213, 221);
    private static final Color BACKGROUND = Color.WHITE;

    private final JPanel statistics = new JPanel(new GridBagLayout());

    private final JPanel[] cards = new JPanel[4];

    private int currentColumns = 4;

    public DashboardPanel() {
        setLayout(new BorderLayout(0, 22));
        setBackground(BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        add(createHeading(), BorderLayout.NORTH);

        statistics.setOpaque(false);
        statistics.setMinimumSize(new Dimension(0, 130));

        cards[0] = createCard(
            "Jumlah Siswa", "432",
            "Siswa aktif terdaftar", "users"
        );

        cards[1] = createCard(
            "Jumlah Guru", "28",
            "Pendidik aktif", "teacher"
        );

        cards[2] = createCard(
            "Jumlah Kelas", "12",
            "Rombel VII, VIII, IX", "classroom"
        );

        cards[3] = createCard(
            "Mata Pelajaran", "11",
            "Kurikulum SMP", "book"
        );

        rebuildStatistics();

        add(statistics, BorderLayout.CENTER);

        statistics.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateColumns();
            }
        });

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateColumns();
            }
        });
    }

    private void updateColumns() {
        int availableWidth =
            statistics.getWidth() > 0
            ? statistics.getWidth()
            : getWidth() - getInsets().left - getInsets().right;

        if (availableWidth <= 0) {
            return;
        }

        int newColumns;

        if (availableWidth >= 900) {
            newColumns = 4;
        } else if (availableWidth >= 280) {
            newColumns = 2;
        } else {
            newColumns = 1;
        }

        if (newColumns != currentColumns) {
            currentColumns = newColumns;
            rebuildStatistics();
            revalidate();
            repaint();
        }
    }

    private void rebuildStatistics() {
        statistics.removeAll();
        statistics.setLayout(new GridBagLayout());

        for (int i = 0; i < cards.length; i++) {
            GridBagConstraints gbc = new GridBagConstraints();

            gbc.gridx = i % currentColumns;
            gbc.gridy = i / currentColumns;

            gbc.weightx = 1.0;
            gbc.weighty = 0.0;

            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.anchor = GridBagConstraints.NORTH;

            gbc.insets = new Insets(0, 8, 16, 8);

            statistics.add(cards[i], gbc);
        }

        // Ruang kosong di bawah kartu agar kartu tidak meregang.
        GridBagConstraints filler = new GridBagConstraints();

        filler.gridx = 0;
        filler.gridy = (cards.length + currentColumns - 1)
            / currentColumns;

        filler.gridwidth = currentColumns;
        filler.weightx = 1.0;
        filler.weighty = 1.0;
        filler.fill = GridBagConstraints.BOTH;

        statistics.add(Box.createGlue(), filler);

        statistics.revalidate();
        statistics.repaint();
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel();
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.setOpaque(false);

        JLabel title = new JLabel("Selamat Datang di SIEJA");
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title.setForeground(PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Sistem Informasi Akademik");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(TEXT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel line = new JPanel();
        line.setBackground(BORDER);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setPreferredSize(new Dimension(1000, 1));
        line.setAlignmentX(Component.LEFT_ALIGNMENT);

        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(subtitle);
        heading.add(Box.createVerticalStrut(17));
        heading.add(line);

        heading.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int width = heading.getWidth();

                int fontSize = width < 380
                    ? 18
                    : width < 560 ? 22 : 28;

                title.setFont(new Font(
                    "Segoe UI",
                    Font.BOLD,
                    fontSize
                ));
            }
        });

        return heading;
    }

    private JPanel createCard(
        String title,
        String value,
        String description,
        String icon
    ) {
        JPanel card = new JPanel(new BorderLayout());

        card.setBackground(Color.WHITE);

        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            new EmptyBorder(13, 16, 12, 13)
        ));

        card.setPreferredSize(new Dimension(260, 130));
        card.setMinimumSize(new Dimension(0, 130));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel name = new JLabel(title);
        name.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        name.setForeground(TEXT);

        JLabel symbol = new JLabel(
            new SIEJAIcon(icon, PRIMARY, 17)
        );

        top.add(name, BorderLayout.WEST);
        top.add(symbol, BorderLayout.EAST);

        JLabel number = new JLabel(value);
        number.setFont(new Font("Segoe UI", Font.BOLD, 23));
        number.setForeground(PRIMARY);

        JLabel detail = new JLabel(description);
        detail.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        detail.setForeground(MUTED);

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setOpaque(false);

        center.add(number);
        center.add(Box.createVerticalStrut(3));
        center.add(detail);

        card.add(top, BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);

        return card;
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(1000, 650);
    }

    @Override
    public int getScrollableUnitIncrement(
        Rectangle visibleRect,
        int orientation,
        int direction
    ) {
        return 20;
    }

    @Override
    public int getScrollableBlockIncrement(
        Rectangle visibleRect,
        int orientation,
        int direction
    ) {
        if (orientation == SwingConstants.VERTICAL) {
            return Math.max(20, visibleRect.height - 20);
        }

        return Math.max(20, visibleRect.width - 20);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        Container parent = getParent();

        return parent instanceof JViewport
            && parent.getHeight() > getPreferredSize().height;
    }
}