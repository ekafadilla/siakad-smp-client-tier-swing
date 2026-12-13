package view.modul.dashboard;

import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import java.util.LinkedHashSet;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import api.RealtimeClient;
import api.SiejaApi;
import view.SIEJAIcon;
import worker.ApiWorker;

public class DashboardPanel extends JPanel implements Scrollable {

    private static final Color PRIMARY = new Color(13, 55, 125);
    private static final Color TEXT = new Color(45, 57, 75);
    private static final Color MUTED = new Color(105, 115, 130);
    private static final Color BORDER = new Color(205, 213, 221);
    private static final Color BACKGROUND = Color.WHITE;

    private final JPanel statistics = new JPanel(new GridBagLayout());

    private final JPanel[] cards = new JPanel[4];
    private final JLabel[] valueLabels = new JLabel[4];
    private final JLabel[] detailLabels = new JLabel[4];
    private final JLabel statusLabel = new JLabel(" ");
    private boolean loading = false;
    private boolean reloadPending = false;

    private final javax.swing.Timer realtimeTimer = createRealtimeTimer();
    private final RealtimeClient.ChangeListener realtimeListener = (resource, action) -> {
        if (RealtimeClient.RESYNC.equals(resource) || "siswa".equals(resource)
            || "guru".equals(resource) || "kelas".equals(resource)
            || "mapel".equals(resource)) {
            realtimeTimer.restart();
        }
    };

    private javax.swing.Timer createRealtimeTimer() {
        javax.swing.Timer timer = new javax.swing.Timer(300, e -> loadStatistics());
        timer.setRepeats(false);
        return timer;
    }

    @Override
    public void addNotify() {
        super.addNotify();
        RealtimeClient.getInstance().addListener(realtimeListener);
    }

    @Override
    public void removeNotify() {
        RealtimeClient.getInstance().removeListener(realtimeListener);
        super.removeNotify();
    }

    private int currentColumns = 4;

    public DashboardPanel() {
        setLayout(new BorderLayout(0, 22));
        setBackground(BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        add(createHeading(), BorderLayout.NORTH);

        statistics.setOpaque(false);
        statistics.setMinimumSize(new Dimension(0, 130));

        cards[0] = createCard(
            "Jumlah Siswa", "...",
            "Memuat data...", "users"
        );

        cards[1] = createCard(
            "Jumlah Guru", "...",
            "Memuat data...", "teacher"
        );

        cards[2] = createCard(
            "Jumlah Kelas", "...",
            "Memuat data...", "classroom"
        );

        cards[3] = createCard(
            "Mata Pelajaran", "...",
            "Memuat data...", "book"
        );

        for (int i = 0; i < cards.length; i++) {
            valueLabels[i] = (JLabel) cards[i].getClientProperty("valueLabel");
            detailLabels[i] = (JLabel) cards[i].getClientProperty("detailLabel");
        }

        rebuildStatistics();

        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(new Color(190, 57, 57));
        statusLabel.setBorder(new EmptyBorder(0, 8, 0, 0));

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(statusLabel, BorderLayout.NORTH);
        center.add(statistics, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        loadStatistics();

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

    /** Memuat data statistik sungguhan dari Application Tier (database). */
    private void loadStatistics() {
        if (loading) {
            reloadPending = true;
            return;
        }

        loading = true;
        reloadPending = false;
        statusLabel.setText(" ");

        ApiWorker.execute(
            () -> SiejaApi.getInstance().client.get("/api/statistik"),
            data -> {
                loading = false;

                JsonObject o = data.getAsJsonObject();

                setCard(0, numberOf(o, "siswa"), "Siswa terdaftar");
                setCard(1, numberOf(o, "guru"), "Pendidik terdaftar");
                setCard(2, numberOf(o, "kelas"), levelsOf(o));
                setCard(3, numberOf(o, "mapel"), "Mata pelajaran terdaftar");

                if (reloadPending) {
                    loadStatistics();
                }
            },
            error -> {
                loading = false;

                for (int i = 0; i < cards.length; i++) {
                    setCard(i, "-", "Data tidak tersedia");
                }

                statusLabel.setText(
                    "Gagal memuat statistik: " + error.getMessage()
                );
            }
        );
    }

    private void setCard(int index, String value, String description) {
        valueLabels[index].setText(value);
        detailLabels[index].setText(description);
    }

    private String numberOf(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull()
            ? String.format("%,d", o.get(key).getAsLong()).replace(',', '.')
            : "0";
    }

    private String levelsOf(JsonObject o) {
        if (!o.has("tingkat") || !o.get("tingkat").isJsonArray()) {
            return "Rombongan belajar";
        }

        Set<String> levels = new LinkedHashSet<>();

        for (JsonElement el : o.getAsJsonArray("tingkat")) {
            levels.add(el.getAsString());
        }

        return levels.isEmpty()
            ? "Rombongan belajar"
            : "Rombel " + String.join(", ", levels);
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

        card.putClientProperty("valueLabel", number);
        card.putClientProperty("detailLabel", detail);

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