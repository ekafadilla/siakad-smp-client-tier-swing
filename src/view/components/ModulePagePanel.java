package view.components;

import javax.swing.BoxLayout;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.print.PrinterJob;
import java.awt.print.PageFormat;
import java.awt.print.Printable;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionListener;
import java.util.HashSet;
import java.util.Set;
import view.component.PagerBar;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import javax.swing.JScrollPane;
import javax.swing.JComponent;
import javax.swing.JComboBox;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import api.RealtimeClient;
import api.SiejaApi;
import worker.ApiWorker;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Kerangka tampilan modul. Operasi data akan dihubungkan ke Controller -> ApiClient
 * -> REST API pada tahap integrasi 3-tier; panel ini tidak memalsukan data MySQL.
 */
public class ModulePagePanel extends JPanel {

    private static final Color PRIMARY = new Color(30, 78, 155);
    private static final Color PRIMARY_DARK = new Color(24, 63, 128);
    private static final Color TEXT = new Color(42, 52, 68);
    private static final Color MUTED = new Color(125, 137, 154);
    private static final Color BORDER = new Color(211, 220, 233);
    private static final Color SURFACE = Color.WHITE;
    private static final Color ROW_ALT = new Color(240, 245, 252);
    private static final Color SELECTED = new Color(229, 239, 255);
    private static final Color HEADER = new Color(35, 75, 135);

    private JPanel contentCards;
    private JPanel studentListBody;

    // Komponen khusus halaman Cetak Jadwal per Kelas
    private JPanel jadwalClassListPanel;
    private JPanel jadwalClassCardsPanel;
    private JPanel jadwalDetailPanel;
    private DefaultTableModel jadwalDetailModel;
    private JTable jadwalDetailTable;
    private JLabel jadwalDetailStatus;
    private List<JadwalKelasOption> jadwalClassOptions =
        new ArrayList<>();
    private JadwalKelasOption selectedJadwalClass;
    private CardLayout contentCardLayout;
    private javax.swing.table.DefaultTableModel studentDetailModel;
    private final List<JsonObject> detailGradeRecords = new ArrayList<>();
    private JTable studentDetailTable;
    private String selectedDetailStudentName = "";
    private String selectedDetailClassName = "";
    private final String title;
    private final boolean reportMode;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JLabel status;
    private final String endpoint;
    private final String idField;
    private final String[] fieldKeys;
    private final String[] editKeys;
    private final String reportEndpoint;
    private final List<JsonObject> records = new ArrayList<>();

    // Data khusus menu Kelola Nilai Siswa
    private final List<JsonObject> siswaRecords = new ArrayList<>();
    private final List<JsonObject> nilaiRecords = new ArrayList<>();
    private Long selectedManageStudentId = null;
    private final List<Long> displayedStudentIds = new ArrayList<>();
    private boolean busy = false;

    // ---- Realtime: muat ulang otomatis saat data berubah di client lain ----
    private Set<String> watchedResources = java.util.Collections.emptySet();
    private boolean backgroundRefresh = false;
    private int pageToRestore = -1;
    private boolean jadwalDetailVisible = false;
    private boolean studentDetailVisible = false;
    private final javax.swing.Timer realtimeTimer = createRealtimeTimer();
    private final RealtimeClient.ChangeListener realtimeListener = (resource, action) -> {
        if (RealtimeClient.RESYNC.equals(resource) || watchedResources.contains(resource)) {
            realtimeTimer.restart();
        }
    };

    private final boolean paginationEnabled;
    private final PagerBar pagerBar;
    private RowFilter<DefaultTableModel, Integer> searchFilter;
    private String currentSearchText = "";
    private String selectedLevel = "";

    // Filter khusus Cetak Daftar Siswa
    private final JComboBox<String> kelasSiswaFilter = new JComboBox<>();
    private String selectedClassName = "";
    private boolean updatingClassSiswaFilter = false;

    // Filter khusus Kelola Nilai Siswa
    private final JComboBox<String> kelasKelolaNilaiFilter = new JComboBox<>();
    private String selectedKelolaNilaiClassName = "";
    private boolean updatingKelolaNilaiFilter = false;

    // Filter khusus Cetak Jadwal per Kelas
    private final JComboBox<LookupOption> kelasJadwalFilter =
        new JComboBox<>();
    private boolean updatingClassJadwalFilter = false;
    private Long selectedJadwalClassId = null;
    private boolean jadwalClassOptionsLoaded = false;

    // Filter khusus Cetak Nilai per Siswa
    private final JComboBox<LookupOption> kelasNilaiFilter =
        new JComboBox<>();

    private Long selectedNilaiClassId = null;

    private boolean updatingNilaiFilters = false;
    private boolean nilaiFilterOptionsLoaded = false;

    // Filter khusus Ampu Mata Pelajaran
    private final JComboBox<String> guruFilter = new JComboBox<>();
    private final JComboBox<String> mapelFilter = new JComboBox<>();
    private String selectedGuruName = "";
    private String selectedMapelName = "";
    private boolean updatingAmpuFilters = false;

    private int currentPage = 1;
    private static final int PAGE_SIZE = 50;

    public ModulePagePanel(String title, String description,
                           String[] columns, boolean reportMode) {
        this(title, description, columns, reportMode, null, null, null, null, null);
    }

    public ModulePagePanel(String title, String description, String[] columns,
                           boolean reportMode, String endpoint, String idField,
                           String[] fieldKeys, String reportEndpoint) {
        this(title, description, columns, reportMode, endpoint, idField, fieldKeys, fieldKeys, reportEndpoint);
    }

    public ModulePagePanel(String title, String description, String[] columns,
                           boolean reportMode, String endpoint, String idField,
                           String[] fieldKeys, String[] editKeys, String reportEndpoint) {
        this(title, description, columns, reportMode, endpoint, idField,
             fieldKeys, editKeys, reportEndpoint, false);
    }

    public ModulePagePanel(String title, String description, String[] columns,
                           boolean reportMode, String endpoint, String idField,
                           String[] fieldKeys, String[] editKeys, String reportEndpoint,
                           boolean paginationEnabled) {
        this.title = title;
        this.reportMode = reportMode;
        this.endpoint = endpoint;
        this.idField = idField;
        this.fieldKeys = fieldKeys == null ? new String[0] : fieldKeys.clone();
        this.editKeys = editKeys == null ? new String[0] : editKeys.clone();
        this.reportEndpoint = reportEndpoint;
        this.paginationEnabled = paginationEnabled;
        this.pagerBar = paginationEnabled ? new PagerBar() : null;
        this.watchedResources = resolveWatchedResources();
        setLayout(new BorderLayout(0, 18));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        add(createHeading(title, description), BorderLayout.NORTH);

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXT);
        table.setBackground(SURFACE);
        table.setRowHeight(43);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(SELECTED);
        table.setSelectionForeground(PRIMARY);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setAutoResizeMode(paginationEnabled ? JTable.AUTO_RESIZE_ALL_COLUMNS : JTable.AUTO_RESIZE_OFF);

        javax.swing.table.JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setForeground(Color.WHITE);
        header.setBackground(HEADER);
        header.setPreferredSize(new Dimension(0, 46));
        header.setOpaque(true);
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);
        header.setDefaultRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(
                JTable t, Object value, boolean selected,
                boolean focus, int row, int column
            ) {
                super.getTableCellRendererComponent(
                    t, value, selected, focus, row, column
                );
                setFont(new Font("Segoe UI", Font.BOLD, 13));
                setForeground(Color.WHITE);
                setBackground(HEADER);
                setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 10));
                setHorizontalAlignment(SwingConstants.CENTER);
                return this;
            }
        });

        javax.swing.table.DefaultTableCellRenderer cellRenderer =
            new javax.swing.table.DefaultTableCellRenderer() {
                @Override
                public java.awt.Component getTableCellRendererComponent(
                    JTable t, Object value, boolean selected,
                    boolean focus, int row, int column
                ) {
                    super.getTableCellRendererComponent(
                        t, value, selected, focus, row, column
                    );
                    setFont(new Font("Segoe UI", Font.PLAIN, 13));
                    if (paginationEnabled) {
                        setHorizontalAlignment(SwingConstants.CENTER);
                    }
                    setBorder(BorderFactory.createEmptyBorder(0, 13, 0, 13));

                    if (selected) {
                        setBackground(SELECTED);
                        setForeground(PRIMARY);
                    } else {
                        setBackground(row % 2 == 0 ? SURFACE : ROW_ALT);
                        setForeground(TEXT);
                    }
                    return this;
                }
            };

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
            table.getColumnModel().getColumn(i).setPreferredWidth(160);
        }

        if (isAmpuMapelForm() && table.getColumnCount() == 2) {
            table.getColumnModel().getColumn(0).setPreferredWidth(350);
            table.getColumnModel().getColumn(1).setPreferredWidth(350);
            table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        }

        sorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(sorter);

        // Urutan khusus laporan daftar siswa:
        // Nama Kelas A-Z, kemudian Nama Siswa A-Z.
        if (isLaporanSiswa()) {
            sorter.setSortKeys(java.util.Arrays.asList(
                new javax.swing.RowSorter.SortKey(
                    2,
                    javax.swing.SortOrder.ASCENDING
                ),
                new javax.swing.RowSorter.SortKey(
                    1,
                    javax.swing.SortOrder.ASCENDING
                )
            ));
        }

        if (isNilaiForm()) {
            table.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    if (e.getClickCount() != 2
                            || !javax.swing.SwingUtilities.isLeftMouseButton(e)) {
                        return;
                    }

                    int viewRow = table.rowAtPoint(e.getPoint());
                    if (viewRow < 0) return;

                    int modelRow = table.convertRowIndexToModel(viewRow);

                    if (modelRow < 0 || modelRow >= siswaRecords.size()) {
                        return;
                    }

                    JsonObject siswa = siswaRecords.get(modelRow);

                    if (!siswa.has("id_siswa")
                            || siswa.get("id_siswa").isJsonNull()) {
                        return;
                    }

                    selectedManageStudentId =
                        siswa.get("id_siswa").getAsLong();

                    showStudentGrades(selectedManageStudentId);
                }
            });

            table.setToolTipText(
                "Klik dua kali nama siswa untuk mengelola seluruh nilainya."
            );
        }
        if (isLaporanNilai()) {
            table.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    if (e.getClickCount() != 2
                            || !javax.swing.SwingUtilities.isLeftMouseButton(e)) {
                        return;
                    }

                    int viewRow = table.rowAtPoint(e.getPoint());

                    if (viewRow < 0) return;

                    int modelRow = table.convertRowIndexToModel(viewRow);

                    if (modelRow < 0
                            || modelRow >= displayedStudentIds.size()) {
                        return;
                    }

                    showStudentGrades(displayedStudentIds.get(modelRow));
                }
            });

            table.setToolTipText(
                "Klik dua kali nama siswa untuk melihat seluruh nilainya."
            );
        }

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(createToolbar(), BorderLayout.NORTH);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(BORDER));
        tableScroll.getViewport().setBackground(Color.WHITE);
        body.add(tableScroll, BorderLayout.CENTER);

        status = new JLabel(endpoint == null && reportEndpoint == null ? "Modul belum dikonfigurasi." : "Menghubungkan ke Application Tier...");
        status.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        status.setForeground(MUTED);
        status.setBorder(BorderFactory.createEmptyBorder(2, 1, 0, 0));
        if (paginationEnabled) {
            JPanel footer = new JPanel(new BorderLayout(0, 6));
            footer.setOpaque(false);
            footer.add(pagerBar, BorderLayout.NORTH);
            footer.add(status, BorderLayout.SOUTH);
            body.add(footer, BorderLayout.SOUTH);

            pagerBar.setOnPageChange(page -> {
                currentPage = page;
                refreshPagination();
            });
        } else {
            body.add(status, BorderLayout.SOUTH);
        }

        studentListBody = body;

        contentCardLayout = new CardLayout();
        contentCards = new JPanel(contentCardLayout);
        contentCards.setOpaque(false);

        if (isLaporanJadwal()) {
            jadwalClassListPanel = createJadwalClassListPanel();

            contentCards.add(
                jadwalClassListPanel,
                "DAFTAR_KELAS_JADWAL"
            );

            jadwalDetailPanel = createJadwalDetailPanel();
            contentCards.add(
                jadwalDetailPanel,
                "DETAIL_JADWAL_KELAS"
            );

            contentCardLayout.show(
                contentCards,
                "DAFTAR_KELAS_JADWAL"
            );
        } else {
            contentCards.add(studentListBody, "DAFTAR_SISWA");
        }

        add(contentCards, BorderLayout.CENTER);
        if (endpoint != null || reportEndpoint != null) {
            javax.swing.SwingUtilities.invokeLater(this::loadData);
        }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        RealtimeClient.getInstance().addListener(realtimeListener);
    }

    @Override
    public void removeNotify() {
        RealtimeClient.getInstance().removeListener(realtimeListener);
        realtimeTimer.stop();
        super.removeNotify();
    }

    private javax.swing.Timer createRealtimeTimer() {
        javax.swing.Timer timer = new javax.swing.Timer(500, e -> refreshFromRealtime());
        timer.setRepeats(false);
        return timer;
    }

    /** Resource apa saja yang datanya tampil di panel ini (termasuk nama relasi seperti wali kelas). */
    private Set<String> resolveWatchedResources() {
        Set<String> w = new HashSet<>();

        if (endpoint != null && endpoint.startsWith("/api/")) {
            w.add(endpoint.substring("/api/".length()));
        }

        if (isKelasForm()) {
            w.add("guru");
        }

        if (isAmpuMapelForm()) {
            w.add("guru");
            w.add("mapel");
        }

        if (isNilaiForm() || isLaporanNilai()) {
            w.add("nilai-siswa");
            w.add("siswa");
            w.add("kelas");
            w.add("mapel");
        }

        if (isLaporanSiswa()) {
            w.add("kelas");
        }

        if (isLaporanJadwal()) {
            w.add("jadwal");
            w.add("hari");
            w.add("kelas");
            w.add("guru");
            w.add("mapel");
            w.add("ampu-mapel");
        }

        return w;
    }

    /** Dipanggil (di EDT) setelah ada perubahan data. Menjaga halaman, filter, dan pencarian saat ini. */
    private void refreshFromRealtime() {
        if (endpoint == null && reportEndpoint == null) return;

        if (busy) {
            realtimeTimer.restart(); // sedang memuat/menyimpan: coba lagi sebentar lagi
            return;
        }

        if (isLaporanJadwal()) {
            refreshLaporanJadwalClassOptions();

            if (jadwalDetailVisible && selectedJadwalClass != null) {
                showJadwalClassDetail(selectedJadwalClass);
            }

            return;
        }

        if (isLaporanNilai()) {
            nilaiFilterOptionsLoaded = false; // daftar kelas pada filter ikut disegarkan
        }

        backgroundRefresh = true;
        pageToRestore = paginationEnabled ? currentPage : -1;
        loadData();
    }

    private JPanel createHeading(String title, String description) {
        JPanel heading = new JPanel(new BorderLayout(0, 7));
        heading.setOpaque(false);
        heading.setBorder(BorderFactory.createEmptyBorder(0, 0, 17, 0));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 25));
        titleLabel.setForeground(new Color(30, 55, 92));

        JLabel subtitle = new JLabel(description);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(MUTED);

        JPanel text = new JPanel(new BorderLayout(0, 7));
        text.setOpaque(false);
        text.add(titleLabel, BorderLayout.NORTH);
        text.add(subtitle, BorderLayout.CENTER);

        JPanel line = new JPanel();
        line.setBackground(BORDER);
        line.setPreferredSize(new Dimension(1, 1));

        heading.add(text, BorderLayout.CENTER);
        heading.add(line, BorderLayout.SOUTH);

        return heading;
    }

    private JPanel createJadwalClassListPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setOpaque(false);
        panel.setBorder(
            BorderFactory.createEmptyBorder(4, 2, 4, 2)
        );

        JPanel header = new JPanel(new BorderLayout(0, 10));
        header.setOpaque(false);

        JPanel actions = new JPanel(
            new FlowLayout(FlowLayout.RIGHT, 8, 0)
        );
        actions.setOpaque(false);

        actions.add(createButton(
            "Ekspor Semua Jadwal",
            e -> exportAllJadwalPdf(),
            true
        ));

        actions.add(createButton(
            "Muat Ulang",
            e -> loadData(),
            false
        ));

        header.add(actions, BorderLayout.SOUTH);
        panel.add(header, BorderLayout.NORTH);

        jadwalClassCardsPanel = new JPanel(
            new GridLayout(0, 3, 14, 14)
        );
        jadwalClassCardsPanel.setOpaque(false);

        JScrollPane scroll = new JScrollPane(
            jadwalClassCardsPanel
        );
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        panel.add(scroll, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createJadwalClassCard(JadwalKelasOption kelas) {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.LineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(18, 18, 18, 18)
        ));
        card.setCursor(new java.awt.Cursor(
            java.awt.Cursor.HAND_CURSOR
        ));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel tingkat = new JLabel("KELAS " + kelas.nama);
        tingkat.setFont(new Font("Segoe UI", Font.BOLD, 19));
        tingkat.setForeground(PRIMARY);

        JLabel badge = new JLabel("JADWAL");
        badge.setFont(new Font("Segoe UI", Font.BOLD, 10));
        badge.setForeground(new Color(35, 91, 174));
        badge.setOpaque(true);
        badge.setBackground(new Color(232, 241, 255));
        badge.setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9));

        top.add(tingkat, BorderLayout.WEST);
        top.add(badge, BorderLayout.EAST);

        JPanel info = new JPanel(new BorderLayout(0, 6));
        info.setOpaque(false);

        JLabel waliLabel = new JLabel("Wali Kelas");
        waliLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        waliLabel.setForeground(MUTED);

        JLabel waliNama = new JLabel(
            kelas.namaWaliKelas == null
                || kelas.namaWaliKelas.trim().isEmpty()
                    ? "Belum ditentukan"
                    : kelas.namaWaliKelas
        );
        waliNama.setFont(new Font("Segoe UI", Font.BOLD, 13));
        waliNama.setForeground(TEXT);

        info.add(waliLabel, BorderLayout.NORTH);
        info.add(waliNama, BorderLayout.CENTER);

        JLabel hint = new JLabel("Klik dua kali untuk melihat jadwal");
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        hint.setForeground(MUTED);

        card.add(top, BorderLayout.NORTH);
        card.add(info, BorderLayout.CENTER);
        card.add(hint, BorderLayout.SOUTH);

        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                card.setBorder(BorderFactory.createCompoundBorder(
                    new javax.swing.border.LineBorder(
                        PRIMARY, 1, true
                    ),
                    BorderFactory.createEmptyBorder(18, 18, 18, 18)
                ));
                card.setBackground(ROW_ALT);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                card.setBorder(BorderFactory.createCompoundBorder(
                    new javax.swing.border.LineBorder(
                        BORDER, 1, true
                    ),
                    BorderFactory.createEmptyBorder(18, 18, 18, 18)
                ));
                card.setBackground(Color.WHITE);
            }

            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2
                        && javax.swing.SwingUtilities.isLeftMouseButton(e)) {
                    showJadwalClassDetail(kelas);
                }
            }
        });

        return card;
    }

    private JPanel createJadwalDetailPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setOpaque(false);
        panel.setBorder(
            BorderFactory.createEmptyBorder(8, 4, 8, 4)
        );

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);

        JButton kembali = new JButton("Kembali");
        kembali.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        kembali.setFocusPainted(false);
        kembali.addActionListener(e -> {
            jadwalDetailVisible = false;
            contentCardLayout.show(
                contentCards,
                "DAFTAR_KELAS_JADWAL"
            );
        });

        JLabel judul = new JLabel("DETAIL JADWAL KELAS");
        judul.setFont(new Font("Segoe UI", Font.BOLD, 17));
        judul.setForeground(PRIMARY_DARK);

        header.add(kembali, BorderLayout.WEST);
        header.add(judul, BorderLayout.CENTER);

        JPanel exportActions = new JPanel(
            new FlowLayout(FlowLayout.RIGHT, 8, 0)
        );
        exportActions.setOpaque(false);

        exportActions.add(createButton(
            "Ekspor CSV",
            e -> exportJadwalCsv(),
            false
        ));

        exportActions.add(createButton(
            "Cetak / Simpan PDF",
            e -> cetakJadwalPdf(),
            true
        ));

        header.add(exportActions, BorderLayout.EAST);

        jadwalDetailModel = new DefaultTableModel(
            new Object[]{
                "Hari",
                "Jam Mulai",
                "Jam Selesai",
                "Mata Pelajaran",
                "Guru Pengampu"
            },
            0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        jadwalDetailTable = new JTable(jadwalDetailModel);
        jadwalDetailTable.setFont(
            new Font("Segoe UI", Font.PLAIN, 13)
        );
        jadwalDetailTable.setRowHeight(42);
        jadwalDetailTable.setFillsViewportHeight(true);
        jadwalDetailTable.setShowVerticalLines(false);
        jadwalDetailTable.setShowHorizontalLines(true);
        jadwalDetailTable.setGridColor(BORDER);
        jadwalDetailTable.setSelectionBackground(SELECTED);
        jadwalDetailTable.setSelectionForeground(PRIMARY);

        javax.swing.table.JTableHeader tableHeader =
            jadwalDetailTable.getTableHeader();

        tableHeader.setFont(
            new Font("Segoe UI", Font.BOLD, 12)
        );
        tableHeader.setForeground(Color.WHITE);
        tableHeader.setBackground(HEADER);
        tableHeader.setPreferredSize(new Dimension(0, 44));
        tableHeader.setReorderingAllowed(false);

        int[] widths = {110, 105, 105, 220, 220};

        for (int i = 0; i < widths.length; i++) {
            jadwalDetailTable.getColumnModel()
                .getColumn(i)
                .setPreferredWidth(widths[i]);
        }

        JScrollPane scroll = new JScrollPane(jadwalDetailTable);
        scroll.setBorder(
            BorderFactory.createLineBorder(BORDER)
        );
        scroll.getViewport().setBackground(Color.WHITE);

        jadwalDetailStatus = new JLabel(
            "Pilih kelas untuk memuat jadwal."
        );
        jadwalDetailStatus.setFont(
            new Font("Segoe UI", Font.PLAIN, 11)
        );
        jadwalDetailStatus.setForeground(MUTED);

        panel.add(header, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(jadwalDetailStatus, BorderLayout.SOUTH);

        return panel;
    }

    private void showJadwalClassDetail(JadwalKelasOption kelas) {
        if (kelas == null) return;

        selectedJadwalClass = kelas;
        jadwalDetailVisible = true;

        jadwalDetailModel.setRowCount(0);

        jadwalDetailStatus.setText(
            "Memuat jadwal kelas " + kelas.nama + "..."
        );

        contentCardLayout.show(
            contentCards,
            "DETAIL_JADWAL_KELAS"
        );

        contentCards.revalidate();
        contentCards.repaint();


        ApiWorker.execute(
            () -> {
                JsonElement data = SiejaApi.getInstance()
                    .laporan.jadwalKelas(kelas.id);

                if (data == null || !data.isJsonArray()) {
                    throw new IllegalStateException(
                        "Format data jadwal dari API tidak valid."
                    );
                }

                return data.getAsJsonArray();
            },
            data -> {
                jadwalDetailModel.setRowCount(0);

                for (JsonElement item : data) {
                    if (!item.isJsonObject()) continue;

                    JsonObject obj = item.getAsJsonObject();

                    String hari = getJadwalJsonString(
                        obj, "nama_hari"
                    );
                    String mulai = getJadwalJsonString(
                        obj, "waktu_mulai"
                    );
                    String selesai = getJadwalJsonString(
                        obj, "waktu_selesai"
                    );
                    String mapel = getJadwalJsonString(
                        obj, "nama_mapel"
                    );
                    String guru = getJadwalJsonString(
                        obj, "nama_guru"
                    );

                    jadwalDetailModel.addRow(new Object[]{
                        hari,
                        mulai,
                        selesai,
                        mapel,
                        guru
                    });
                }

                jadwalDetailStatus.setText(
                    "Kelas " + kelas.nama
                    + " | Wali kelas: "
                    + (kelas.namaWaliKelas.isEmpty()
                        ? "Belum ditentukan"
                        : kelas.namaWaliKelas)
                    + " | Total "
                    + jadwalDetailModel.getRowCount()
                    + " jadwal."
                );
            },
            error -> {
                jadwalDetailStatus.setText(
                    "Gagal memuat jadwal: "
                    + error.getMessage()
                );
            }
        );
    }

    private String getJadwalJsonString(
        JsonObject obj,
        String key
    ) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) {
            return "-";
        }

        return obj.get(key).getAsString();
    }
    private JPanel createToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        JPanel actions = new JPanel(
            new FlowLayout(FlowLayout.LEFT, 6, 0)
        );
        actions.setOpaque(false);

        if (reportMode && "Cetak Daftar Guru".equals(title)) {
            actions.add(createButton(
                "Muat Ulang",
                e -> loadData(),
                false
            ));
            actions.add(createButton(
                "Ekspor CSV",
                e -> exportCsv(),
                false
            ));
            actions.add(createButton(
                "Cetak / Simpan PDF",
                e -> exportGuruPdf(),
                true
            ));
        } else if (isLaporanSiswa()) {
            actions.add(createButton(
                "Muat Laporan",
                e -> loadData(),
                false
            ));
            actions.add(createButton(
                "Muat Ulang",
                e -> loadData(),
                false
            ));
            actions.add(createButton(
                "Ekspor CSV",
                e -> exportCsv(),
                false
            ));
            actions.add(createButton(
                "Cetak / Simpan PDF",
                e -> exportSiswaPdf(),
                true
            ));
        } else if (reportMode) {
            actions.add(createButton(
                "Muat Laporan",
                e -> loadData(),
                false
            ));
            actions.add(createButton(
                "Muat Ulang",
                e -> loadData(),
                false
            ));
            actions.add(createButton(
                "Ekspor CSV",
                e -> exportCsv(),
                true
            ));
        } else if (isNilaiForm()) {
            actions.add(createButton(
                "Muat Ulang",
                e -> loadData(),
                false
            ));
        } else {
            actions.add(createButton(
                "Tambah",
                e -> showForm(false),
                true
            ));
            actions.add(createButton(
                "Ubah",
                e -> showForm(true),
                false
            ));
            actions.add(createButton(
                "Hapus",
                e -> deleteSelected(),
                false
            ));
            actions.add(createButton(
                "Muat Ulang",
                e -> loadData(),
                false
            ));
        }

        JTextField search = new JTextField();
        search.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        search.setForeground(TEXT);
        search.setPreferredSize(new Dimension(200, 36));
        search.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.LineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(0, 12, 0, 12)
        ));
        search.setToolTipText("Cari data pada tabel");
        search.putClientProperty(
            "JTextField.placeholderText",
            "Cari data..."
        );

        search.getDocument().addDocumentListener(new DocumentListener() {
            private void applyFilter() {
                String value = search.getText().trim();
                currentSearchText = value;

                searchFilter = value.isEmpty()
                    ? null
                    : RowFilter.regexFilter(
                        "(?i)" + java.util.regex.Pattern.quote(value)
                    );

                if (paginationEnabled) {
                    currentPage = 1;
                    refreshPagination();
                } else {
                    sorter.setRowFilter(searchFilter);
                }

                status.setText(
                    value.isEmpty()
                        ? "Belum ada data. Menunggu pemuatan dari REST API."
                        : "Hasil pencarian: " + sorter.getViewRowCount() + " data"
                );
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });

        JPanel searchWrapper = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchWrapper.setOpaque(false);

        if (isKelasForm()) {
            javax.swing.JComboBox<String> levelFilter =
                new javax.swing.JComboBox<>(
                    new String[]{"Semua Tingkat", "VII", "VIII", "IX"}
                );

            levelFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            levelFilter.setPreferredSize(new Dimension(145, 36));
            levelFilter.setFocusable(false);

            levelFilter.addActionListener(e -> {
                String selected = (String) levelFilter.getSelectedItem();
                selectedLevel = "Semua Tingkat".equals(selected) ? "" : selected;
                currentPage = 1;
                refreshPagination();
            });

            searchWrapper.add(levelFilter);
        }

        if (isAmpuMapelForm()) {
            guruFilter.addItem("Semua Guru");
            mapelFilter.addItem("Semua Mata Pelajaran");

            guruFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            mapelFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));

            guruFilter.setPreferredSize(new Dimension(155, 36));
            mapelFilter.setPreferredSize(new Dimension(185, 36));

            guruFilter.setFocusable(false);
            mapelFilter.setFocusable(false);

            guruFilter.addActionListener(e -> {
                if (updatingAmpuFilters) return;

                String selected = (String) guruFilter.getSelectedItem();
                selectedGuruName =
                    selected == null || "Semua Guru".equals(selected)
                        ? "" : selected;

                currentPage = 1;
                refreshPagination();
            });

            mapelFilter.addActionListener(e -> {
                if (updatingAmpuFilters) return;

                String selected = (String) mapelFilter.getSelectedItem();
                selectedMapelName =
                    selected == null || "Semua Mata Pelajaran".equals(selected)
                        ? "" : selected;

                currentPage = 1;
                refreshPagination();
            });

            searchWrapper.add(guruFilter);
            searchWrapper.add(mapelFilter);
        }

        if (isNilaiForm()) {
            kelasKelolaNilaiFilter.addItem("Semua Kelas");
            kelasKelolaNilaiFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            kelasKelolaNilaiFilter.setPreferredSize(new Dimension(145, 36));
            kelasKelolaNilaiFilter.setFocusable(false);
            kelasKelolaNilaiFilter.setToolTipText("Filter siswa berdasarkan kelas");

            kelasKelolaNilaiFilter.addActionListener(e -> {
                if (updatingKelolaNilaiFilter) return;

                String selected = (String) kelasKelolaNilaiFilter.getSelectedItem();
                selectedKelolaNilaiClassName =
                    selected == null || "Semua Kelas".equals(selected)
                        ? "" : selected;

                currentPage = 1;
                refreshPagination();
            });

            searchWrapper.add(kelasKelolaNilaiFilter);
        }

        if (isLaporanSiswa()) {
            kelasSiswaFilter.addItem("Semua Kelas");
            kelasSiswaFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            kelasSiswaFilter.setPreferredSize(new Dimension(135, 36));
            kelasSiswaFilter.setFocusable(false);
            kelasSiswaFilter.setToolTipText("Filter berdasarkan kelas");

            kelasSiswaFilter.addActionListener(e -> {
                if (updatingClassSiswaFilter) return;

                String selected =
                    (String) kelasSiswaFilter.getSelectedItem();

                selectedClassName =
                    selected == null || "Semua Kelas".equals(selected)
                        ? "" : selected;

                currentPage = 1;
                refreshPagination();
            });

            searchWrapper.add(kelasSiswaFilter);
        }

        if (isLaporanNilai()) {
            kelasNilaiFilter.setFont(
                new Font("Segoe UI", Font.PLAIN, 12)
            );
            kelasNilaiFilter.setPreferredSize(
                new Dimension(145, 36)
            );
            kelasNilaiFilter.setFocusable(false);
            kelasNilaiFilter.setToolTipText(
                "Filter laporan berdasarkan kelas"
            );


            kelasNilaiFilter.addActionListener(e -> {
                if (updatingNilaiFilters) return;

                LookupOption selected =
                    (LookupOption) kelasNilaiFilter.getSelectedItem();

                selectedNilaiClassId =
                    selected == null ? null : selected.id;

                currentPage = 1;
                loadData();
            });


            searchWrapper.add(kelasNilaiFilter);

        }



        searchWrapper.add(search);

        toolbar.add(actions, BorderLayout.WEST);
        toolbar.add(searchWrapper, BorderLayout.EAST);

        toolbar.addComponentListener(new java.awt.event.ComponentAdapter() {
            private boolean compactMode = false;
            private boolean veryCompactMode = false;

            private void updateToolbarLayout() {
                int width = toolbar.getWidth();
                boolean compact = width < 620;
                boolean veryCompact = width < 420;

                if (compact == compactMode
                    && veryCompact == veryCompactMode) {
                    if (compact) {
                        search.setPreferredSize(new Dimension(
                            Math.max(160, width), 36
                        ));
                    }
                    return;
                }

                compactMode = compact;
                veryCompactMode = veryCompact;

                toolbar.removeAll();

                if (compact) {
                    toolbar.setLayout(
                        new java.awt.GridLayout(2, 1, 0, 9)
                    );

                    if (veryCompact) {
                        actions.setLayout(
                            new java.awt.GridLayout(2, 2, 9, 8)
                        );
                    } else {
                        actions.setLayout(
                            new FlowLayout(FlowLayout.LEFT, 6, 0)
                        );
                    }

                    search.setPreferredSize(new Dimension(
                        Math.max(160, width), 36
                    ));

                    toolbar.add(actions);
                    toolbar.add(searchWrapper);
                } else {
                    toolbar.setLayout(new BorderLayout(12, 0));

                    actions.setLayout(
                        new FlowLayout(FlowLayout.LEFT, 6, 0)
                    );

                    search.setPreferredSize(
                        new Dimension(200, 36)
                    );

                    toolbar.add(actions, BorderLayout.WEST);
                    toolbar.add(searchWrapper, BorderLayout.EAST);
                }

                toolbar.revalidate();
                toolbar.repaint();
            }

            @Override
            public void componentResized(
                java.awt.event.ComponentEvent e
            ) {
                updateToolbarLayout();
            }

            @Override
            public void componentShown(
                java.awt.event.ComponentEvent e
            ) {
                updateToolbarLayout();
            }
        });

        return toolbar;
    }

    private void refreshPagination() {
        if (!paginationEnabled || pagerBar == null) return;

        // Gabungkan pencarian teks dan filter tingkat kelas.
        RowFilter<DefaultTableModel, Integer> combinedFilter =
            new RowFilter<DefaultTableModel, Integer>() {
                @Override
                public boolean include(
                    Entry<? extends DefaultTableModel, ? extends Integer> entry
                ) {
                    boolean matchesSearch =
                        searchFilter == null || searchFilter.include(entry);

                    if (isAmpuMapelForm()) {
                        String namaGuru = String.valueOf(entry.getValue(0)).trim();
                        String namaMapel = String.valueOf(entry.getValue(1)).trim();

                        boolean matchesGuru = selectedGuruName.isEmpty()
                            || selectedGuruName.equalsIgnoreCase(namaGuru);

                        boolean matchesMapel = selectedMapelName.isEmpty()
                            || selectedMapelName.equalsIgnoreCase(namaMapel);

                        return matchesSearch && matchesGuru && matchesMapel;
                    }

        if (isNilaiForm()) {
            String namaKelas = String.valueOf(entry.getValue(1)).trim();
            boolean matchesKelas =
                selectedKelolaNilaiClassName.isEmpty()
                || selectedKelolaNilaiClassName.equalsIgnoreCase(namaKelas);
            return matchesSearch && matchesKelas;
        }

                    if (isLaporanSiswa()) {
                        String namaKelas =
                            String.valueOf(entry.getValue(2)).trim();

                        boolean matchesKelas = selectedClassName.isEmpty()
                            || selectedClassName.equalsIgnoreCase(namaKelas);

                        return matchesSearch && matchesKelas;
                    }

                    if (!isKelasForm()) {
                        return matchesSearch;
                    }

                    String level = String.valueOf(entry.getValue(1)).trim();
                    boolean matchesLevel =
                        selectedLevel.isEmpty()
                            || selectedLevel.equalsIgnoreCase(level);

                    return matchesSearch && matchesLevel;
                }
            };

        // Hitung jumlah data setelah seluruh filter diterapkan.
        sorter.setRowFilter(combinedFilter);

        int totalRows = sorter.getViewRowCount();
        int totalPages = Math.max(1, (int) Math.ceil(totalRows / (double) PAGE_SIZE));

        currentPage = Math.max(1, Math.min(currentPage, totalPages));

        int start = (currentPage - 1) * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, totalRows);

        Set<Integer> pageRows = new HashSet<>();

        for (int viewRow = start; viewRow < end; viewRow++) {
            pageRows.add(sorter.convertRowIndexToModel(viewRow));
        }

        // Gabungkan filter pencarian dengan batas baris halaman.
        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                return pageRows.contains(entry.getIdentifier())
                    && combinedFilter.include(entry);
            }
        });

        pagerBar.update(currentPage, totalPages);
        pagerBar.setBusy(busy);
    }
    private JButton createButton(
        String text,
        ActionListener action,
        boolean primary
    ) {
        JButton button = new JButton(text);

        button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setPreferredSize(new Dimension(
            text.equals("Muat Ulang") ? 88 :
            text.equals("Muat Laporan") ? 92 :
            text.equals("Ekspor CSV") ? 92 : text.equals("Cetak / Simpan PDF") ? 150 : 76,
            36
        ));
        button.setFocusPainted(false);
        button.setBorderPainted(true);
        button.setContentAreaFilled(true);
        button.setOpaque(true);
        button.setCursor(
            new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR)
        );
        button.setRolloverEnabled(false);

        Color normalBackground;
        Color hoverBackground;
        Color foreground;
        Color borderColor;

        if (primary) {
            normalBackground = new Color(35, 91, 174);
            hoverBackground = new Color(25, 72, 145);
            foreground = Color.WHITE;
            borderColor = new Color(35, 91, 174);
        } else if (text.equals("Ubah")) {
            normalBackground = new Color(232, 241, 255);
            hoverBackground = new Color(215, 230, 252);
            foreground = new Color(35, 91, 174);
            borderColor = new Color(190, 211, 242);
        } else if (text.equals("Hapus")) {
            normalBackground = new Color(255, 238, 238);
            hoverBackground = new Color(255, 222, 222);
            foreground = new Color(190, 57, 57);
            borderColor = new Color(245, 205, 205);
        } else {
            normalBackground = SURFACE;
            hoverBackground = ROW_ALT;
            foreground = PRIMARY;
            borderColor = BORDER;
        }

        button.setBackground(normalBackground);
        button.setForeground(foreground);
        button.setBorder(
            new javax.swing.border.LineBorder(borderColor, 1, true)
        );

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (button.isEnabled()) {
                    button.setBackground(hoverBackground);
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(normalBackground);
            }
        });

        button.addActionListener(action);

        return button;
    }

    private void loadData() {
        if (busy) return;

        if (endpoint == null && reportEndpoint == null) {
            setStatus("Endpoint API belum dikonfigurasi.");
            return;
        }

        // Alur khusus menu Kelola Nilai Siswa
        if (isNilaiForm()) {
            loadKelolaNilaiData();
            return;
        }

        if (isLaporanNilai() && !nilaiFilterOptionsLoaded) {
            refreshLaporanNilaiFilterOptions();
            return;
        }

        if (isLaporanJadwal()) {
            refreshLaporanJadwalClassOptions();
            return;
        }

        busy = true;
        final boolean silent = backgroundRefresh;
        final int restorePage = pageToRestore;
        backgroundRefresh = false;
        pageToRestore = -1;
        setStatus(silent ? "Menyinkronkan data..." : "Memuat data dari Application Tier...");

        ApiWorker.execute(() -> {
            if (reportEndpoint != null) {
                if (reportEndpoint.equals("jadwal")) {
                    return SiejaApi.getInstance().laporan
                        .jadwalKelas(selectedJadwalClassId);
                }

                if (reportEndpoint.equals("nilai")) {
                    return SiejaApi.getInstance().laporan.nilaiSiswa(
                        selectedNilaiClassId,
                        null
                    );
                }
            }

            return SiejaApi.getInstance().client.get(endpoint);
        }, data -> {
            busy = false;
            records.clear();
            displayedStudentIds.clear();
            tableModel.setRowCount(0);

            if (data != null && data.isJsonArray()) {
                JsonArray arr = data.getAsJsonArray();

                if (isLaporanNilai()) {
                    Map<Long, JsonObject> siswaUnik = new LinkedHashMap<>();

                    for (JsonElement el : arr) {
                        if (!el.isJsonObject()) continue;

                        JsonObject obj = el.getAsJsonObject();
                        records.add(obj);

                        if (!obj.has("id_siswa")
                                || obj.get("id_siswa").isJsonNull()) {
                            continue;
                        }

                        long idSiswa = obj.get("id_siswa").getAsLong();

                        if (idSiswa > 0) {
                            siswaUnik.putIfAbsent(idSiswa, obj);
                        }
                    }

                    for (Map.Entry<Long, JsonObject> entry : siswaUnik.entrySet()) {
                        JsonObject siswa = entry.getValue();

                        displayedStudentIds.add(entry.getKey());

                        tableModel.addRow(new Object[]{
                            siswa.has("nama_siswa")
                                && !siswa.get("nama_siswa").isJsonNull()
                                    ? siswa.get("nama_siswa").getAsString() : "",
                            siswa.has("nama_kelas")
                                && !siswa.get("nama_kelas").isJsonNull()
                                    ? siswa.get("nama_kelas").getAsString() : ""
                        });
                    }
                } else {
                    for (JsonElement el : arr) {
                        if (!el.isJsonObject()) continue;

                        JsonObject obj = el.getAsJsonObject();
                        records.add(obj);

                        Object[] row = new Object[tableModel.getColumnCount()];

                        for (int i = 0; i < row.length; i++) {
                            String key = i < fieldKeys.length
                                ? fieldKeys[i] : null;

                            row[i] = key != null
                                    && obj.has(key)
                                    && !obj.get(key).isJsonNull()
                                ? obj.get(key).getAsString() : "";
                        }

                        tableModel.addRow(row);
                    }
                }
            }

            if (isAmpuMapelForm()) {
                refreshAmpuFilterOptions();
            }

            if (isLaporanSiswa()) {
                refreshLaporanSiswaClassOptions();
            }

            if (isLaporanJadwal() && !jadwalClassOptionsLoaded) {
                refreshLaporanJadwalClassOptions();
            }

            if (paginationEnabled) {
                currentPage = restorePage > 0 ? restorePage : 1;
                refreshPagination();
            }

            setStatus(
                isLaporanNilai()
                    ? "Berhasil memuat " + displayedStudentIds.size()
                        + " siswa unik dari " + records.size() + " data nilai."
                    : "Berhasil memuat " + records.size()
                        + " data dari Application Tier."
            );
        }, error -> {
            busy = false;
            setStatus("Gagal memuat data: " + error.getMessage());

            if (silent) return; // refresh latar belakang: jangan ganggu pengguna dengan dialog

            JOptionPane.showMessageDialog(
                this,
                error.getMessage(),
                "Kesalahan API",
                JOptionPane.ERROR_MESSAGE
            );
        });
    }

    private void refreshKelolaNilaiClassOptions() {
        if (!isNilaiForm()) return;

        updatingKelolaNilaiFilter = true;

        final String previousClass = selectedKelolaNilaiClassName;

        java.util.Set<String> daftarKelas = new java.util.TreeSet<>(
            String.CASE_INSENSITIVE_ORDER
        );

        for (JsonObject siswa : siswaRecords) {
            if (siswa.has("nama_kelas") && !siswa.get("nama_kelas").isJsonNull()) {
                String namaKelas = siswa.get("nama_kelas").getAsString().trim();
                if (!namaKelas.isEmpty()) {
                    daftarKelas.add(namaKelas);
                }
            }
        }

        kelasKelolaNilaiFilter.removeAllItems();
        kelasKelolaNilaiFilter.addItem("Semua Kelas");

        for (String namaKelas : daftarKelas) {
            kelasKelolaNilaiFilter.addItem(namaKelas);
        }

        selectedKelolaNilaiClassName = "";
        kelasKelolaNilaiFilter.setSelectedIndex(0);

        // Pertahankan kelas yang sedang dipilih jika masih ada (penting untuk refresh realtime).
        if (previousClass != null && !previousClass.isEmpty()) {
            for (String namaKelas : daftarKelas) {
                if (namaKelas.equalsIgnoreCase(previousClass)) {
                    kelasKelolaNilaiFilter.setSelectedItem(namaKelas);
                    selectedKelolaNilaiClassName = namaKelas;
                    break;
                }
            }
        }

        updatingKelolaNilaiFilter = false;
    }

    private void loadKelolaNilaiData() {
        if (busy) return;

        busy = true;
        final boolean silent = backgroundRefresh;
        final int restorePage = pageToRestore;
        backgroundRefresh = false;
        pageToRestore = -1;
        setStatus(silent ? "Menyinkronkan data..." : "Memuat daftar siswa dan data nilai...");

        ApiWorker.execute(
            () -> {
                JsonElement siswaData = SiejaApi.getInstance()
                    .client.get("/api/siswa");

                JsonElement nilaiData = SiejaApi.getInstance()
                    .client.get("/api/nilai-siswa");

                if (siswaData == null || !siswaData.isJsonArray()
                        || nilaiData == null || !nilaiData.isJsonArray()) {
                    throw new IllegalStateException(
                        "Respons daftar siswa atau data nilai tidak valid."
                    );
                }

                return new JsonArray[]{
                    siswaData.getAsJsonArray(),
                    nilaiData.getAsJsonArray()
                };
            },
            data -> {
                busy = false;

                siswaRecords.clear();
                nilaiRecords.clear();
                records.clear();
                displayedStudentIds.clear();
                tableModel.setRowCount(0);

                for (JsonElement element : data[0]) {
                    if (!element.isJsonObject()) continue;

                    JsonObject siswa = element.getAsJsonObject();

                    if (!siswa.has("id_siswa")
                            || siswa.get("id_siswa").isJsonNull()) {
                        continue;
                    }

                    siswaRecords.add(siswa);
                    records.add(siswa);

                    String nama = siswa.has("nama")
                            && !siswa.get("nama").isJsonNull()
                        ? siswa.get("nama").getAsString() : "";

                    String kelas = siswa.has("nama_kelas")
                            && !siswa.get("nama_kelas").isJsonNull()
                        ? siswa.get("nama_kelas").getAsString() : "";

                    tableModel.addRow(new Object[]{nama, kelas});
                }

            refreshKelolaNilaiClassOptions();

                for (JsonElement element : data[1]) {
                    if (!element.isJsonObject()) continue;
                    nilaiRecords.add(element.getAsJsonObject());
                }

                // Rapor siswa yang sedang dibuka ikut disegarkan agar nilai terbaru langsung tampil.
                if (studentDetailVisible && selectedManageStudentId != null) {
                    showStudentGrades(selectedManageStudentId);
                }

                setStatus(
                    "Berhasil memuat " + siswaRecords.size()
                    + " siswa dan " + nilaiRecords.size() + " data nilai."
                );

                if (paginationEnabled) {
                    currentPage = restorePage > 0 ? restorePage : 1;
                    refreshPagination();
                }
            },
            error -> {
                busy = false;
                setStatus("Gagal memuat data: " + error.getMessage());

                if (silent) return;

                JOptionPane.showMessageDialog(
                    this,
                    error.getMessage(),
                    "Kesalahan API",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        );
    }
    private boolean isLaporanSiswa() {
        return reportMode
            && paginationEnabled
            && "/api/siswa".equals(endpoint)
            && "Cetak Daftar Siswa".equals(title);
    }

    private boolean isLaporanJadwal() {
        return reportMode
            && "jadwal".equals(reportEndpoint)
            && "Cetak Jadwal per Kelas".equals(title);
    }

    private boolean isLaporanNilai() {
        return reportMode
            && "nilai".equals(reportEndpoint)
            && "Cetak Nilai per Siswa".equals(title);
    }

    private boolean isKelasForm() {
        return "/api/kelas".equals(endpoint) && "Kelola Kelas".equals(title);
    }

    private boolean isAmpuMapelForm() {
        return "/api/ampu-mapel".equals(endpoint)
            && "Ampu Mata Pelajaran".equals(title);
    }

    private boolean isNilaiForm() {
        return "/api/nilai-siswa".equals(endpoint)
            && "Kelola Nilai Siswa".equals(title);
    }

    private void refreshAmpuFilterOptions() {
        if (!isAmpuMapelForm()) return;

        updatingAmpuFilters = true;

        String oldGuru = selectedGuruName;
        String oldMapel = selectedMapelName;

        java.util.Set<String> daftarGuru = new java.util.TreeSet<>(
            String.CASE_INSENSITIVE_ORDER
        );
        java.util.Set<String> daftarMapel = new java.util.TreeSet<>(
            String.CASE_INSENSITIVE_ORDER
        );

        for (JsonObject record : records) {
            if (record.has("nama_guru") && !record.get("nama_guru").isJsonNull()) {
                String nama = record.get("nama_guru").getAsString().trim();
                if (!nama.isEmpty()) daftarGuru.add(nama);
            }

            if (record.has("nama_mapel") && !record.get("nama_mapel").isJsonNull()) {
                String nama = record.get("nama_mapel").getAsString().trim();
                if (!nama.isEmpty()) daftarMapel.add(nama);
            }
        }

        guruFilter.removeAllItems();
        guruFilter.addItem("Semua Guru");
        for (String nama : daftarGuru) guruFilter.addItem(nama);

        mapelFilter.removeAllItems();
        mapelFilter.addItem("Semua Mata Pelajaran");
        for (String nama : daftarMapel) mapelFilter.addItem(nama);

        if (!oldGuru.isEmpty()) guruFilter.setSelectedItem(oldGuru);
        if (!oldMapel.isEmpty()) mapelFilter.setSelectedItem(oldMapel);

        selectedGuruName = oldGuru;
        selectedMapelName = oldMapel;

        updatingAmpuFilters = false;
    }

    private void refreshLaporanSiswaClassOptions() {
        if (!isLaporanSiswa()) return;

        String oldClass = selectedClassName;

        setStatus("Memuat daftar kelas...");


        ApiWorker.execute(
            () -> {
                JsonElement data = SiejaApi.getInstance()
                    .client.get("/api/kelas");

                if (data == null || !data.isJsonArray()) {
                    throw new IllegalStateException(
                        "Format daftar kelas dari API tidak valid."
                    );
                }

                return data.getAsJsonArray();
            },
            data -> {
                updatingClassSiswaFilter = true;

                java.util.Set<String> daftarKelas =
                    new java.util.TreeSet<>(
                        String.CASE_INSENSITIVE_ORDER
                    );

                for (JsonElement item : data) {
                    if (!item.isJsonObject()) continue;

                    JsonObject kelas = item.getAsJsonObject();

                    if (!kelas.has("nama")
                            || kelas.get("nama").isJsonNull()) {
                        continue;
                    }

                    String nama = kelas.get("nama")
                        .getAsString().trim();

                    if (!nama.isEmpty()) {
                        daftarKelas.add(nama);
                    }
                }

                kelasSiswaFilter.removeAllItems();
                kelasSiswaFilter.addItem("Semua Kelas");

                for (String nama : daftarKelas) {
                    kelasSiswaFilter.addItem(nama);
                }

                if (!oldClass.isEmpty()
                        && daftarKelas.contains(oldClass)) {
                    kelasSiswaFilter.setSelectedItem(oldClass);
                    selectedClassName = oldClass;
                } else {
                    kelasSiswaFilter.setSelectedIndex(0);
                    selectedClassName = "";
                }

                updatingClassSiswaFilter = false;

                currentPage = 1;
                refreshPagination();

                setStatus(
                    "Berhasil memuat " + daftarKelas.size()
                    + " pilihan kelas."
                );
            },
            error -> {
                updatingClassSiswaFilter = false;
                setStatus(
                    "Gagal memuat daftar kelas: "
                    + error.getMessage()
                );
            }
        );
    }

    private void refreshLaporanNilaiFilterOptions() {
        if (!isLaporanNilai() || nilaiFilterOptionsLoaded) {
            return;
        }

        updatingNilaiFilters = true;
        busy = true;


        ApiWorker.execute(
            () -> {
                JsonElement kelasData = SiejaApi.getInstance()
                    .client.get("/api/kelas");

                if (kelasData == null || !kelasData.isJsonArray()) {
                    throw new IllegalStateException(
                        "Format daftar kelas tidak valid."
                    );
                }

                return kelasData.getAsJsonArray();
            },
            data -> {
                List<LookupOption> daftarKelas = new ArrayList<>();

                for (JsonElement item : data) {
                    if (!item.isJsonObject()) continue;

                    JsonObject obj = item.getAsJsonObject();

                    if (!obj.has("id_kelas") || !obj.has("nama")
                            || obj.get("id_kelas").isJsonNull()
                            || obj.get("nama").isJsonNull()) {
                        continue;
                    }

                    long id = obj.get("id_kelas").getAsLong();
                    String nama = obj.get("nama").getAsString().trim();

                    if (id > 0 && !nama.isEmpty()) {
                        daftarKelas.add(new LookupOption(id, nama));
                    }
                }

                daftarKelas.sort((a, b) ->
                    String.CASE_INSENSITIVE_ORDER.compare(a.nama, b.nama)
                );

                kelasNilaiFilter.removeAllItems();
                kelasNilaiFilter.addItem(
                    new LookupOption(null, "Semua Kelas")
                );

                LookupOption pilihanKelas = null;

                for (LookupOption option : daftarKelas) {
                    kelasNilaiFilter.addItem(option);

                    if (selectedNilaiClassId != null
                            && selectedNilaiClassId.equals(option.id)) {
                        pilihanKelas = option;
                    }
                }

                kelasNilaiFilter.setSelectedItem(
                    pilihanKelas == null
                        ? kelasNilaiFilter.getItemAt(0)
                        : pilihanKelas
                );

                selectedNilaiClassId =
                    pilihanKelas == null ? null : pilihanKelas.id;

                updatingNilaiFilters = false;
                nilaiFilterOptionsLoaded = true;
                busy = false;

                setStatus(
                    "Pilihan filter berhasil dimuat: "
                    + daftarKelas.size() + " kelas."
                );

                loadData();
            },
            error -> {
                updatingNilaiFilters = false;
                busy = false;
                setStatus(
                    "Gagal memuat daftar kelas: " + error.getMessage()
                );
            }
        );
    }
    private void refreshLaporanJadwalClassOptions() {
        if (!isLaporanJadwal()) return;

        setStatus("Memuat daftar kelas...");


        ApiWorker.execute(
            () -> {
                JsonElement data = SiejaApi.getInstance()
                    .client.get("/api/kelas");

                if (data == null || !data.isJsonArray()) {
                    throw new IllegalStateException(
                        "Format daftar kelas dari API tidak valid."
                    );
                }

                return data.getAsJsonArray();
            },
            data -> {
                jadwalClassOptions.clear();

                for (JsonElement item : data) {
                    if (!item.isJsonObject()) continue;

                    JsonObject kelas = item.getAsJsonObject();

                    if (!kelas.has("id_kelas")
                            || !kelas.has("nama")
                            || kelas.get("id_kelas").isJsonNull()
                            || kelas.get("nama").isJsonNull()) {
                        continue;
                    }

                    long id = kelas.get("id_kelas").getAsLong();
                    String nama = kelas.get("nama")
                        .getAsString().trim();

                    String wali = kelas.has("nama_wali_kelas")
                            && !kelas.get("nama_wali_kelas").isJsonNull()
                        ? kelas.get("nama_wali_kelas").getAsString().trim()
                        : "";

                    if (id > 0 && !nama.isEmpty()) {
                        jadwalClassOptions.add(
                            new JadwalKelasOption(id, nama, wali)
                        );
                    }
                }

                jadwalClassOptions.sort(
                    (a, b) -> String.CASE_INSENSITIVE_ORDER.compare(
                        a.nama, b.nama
                    )
                );

                jadwalClassCardsPanel.removeAll();

                for (JadwalKelasOption kelas : jadwalClassOptions) {
                    jadwalClassCardsPanel.add(
                        createJadwalClassCard(kelas)
                    );
                }

                jadwalClassCardsPanel.revalidate();
                jadwalClassCardsPanel.repaint();

                jadwalClassOptionsLoaded = true;

                setStatus(
                    "Berhasil memuat "
                    + jadwalClassOptions.size()
                    + " kelas."
                );
            },
            error -> {
                setStatus(
                    "Gagal memuat daftar kelas: "
                    + error.getMessage()
                );
            }
        );
    }
    private void showForm(boolean edit) {
        if (endpoint == null || editKeys.length == 0) return;

        if (isAmpuMapelForm()) {
            if (edit && table.getSelectedRow() < 0) {
                JOptionPane.showMessageDialog(this,
                    "Pilih data yang ingin diubah terlebih dahulu.");
                return;
            }

            busy = true;
            setStatus("Memuat daftar guru dan mata pelajaran...");

            ApiWorker.execute(
                () -> {
                    JsonElement guru = SiejaApi.getInstance()
                        .client.get("/api/guru");
                    JsonElement mapel = SiejaApi.getInstance()
                        .client.get("/api/mapel");

                    if (guru == null || !guru.isJsonArray()
                            || mapel == null || !mapel.isJsonArray()) {
                        throw new IllegalStateException(
                            "Format daftar guru atau mata pelajaran tidak valid."
                        );
                    }

                    return new JsonArray[]{
                        guru.getAsJsonArray(),
                        mapel.getAsJsonArray()
                    };
                },
                data -> {
                    busy = false;
                    setStatus("Berhasil memuat " + records.size()
                        + " data dari Application Tier.");

                    boolean guruKosong = !hasLookupItems(data[0], "id_guru");
                    boolean mapelKosong = !hasLookupItems(data[1], "id_mapel");

                    if (guruKosong || mapelKosong) {
                        String pesan;

                        if (guruKosong && mapelKosong) {
                            pesan = "Data guru dan data mata pelajaran belum tersedia.\n"
                                + "Tambahkan data di menu Kelola Data Guru dan "
                                + "Kelola Mapel terlebih dahulu.";
                        } else if (guruKosong) {
                            pesan = "Data guru belum tersedia.\n"
                                + "Tambahkan data di menu Kelola Data Guru terlebih dahulu.";
                        } else {
                            pesan = "Data mata pelajaran belum tersedia.\n"
                                + "Tambahkan data di menu Kelola Mapel terlebih dahulu.";
                        }

                        JOptionPane.showMessageDialog(this, pesan,
                            "Data Belum Tersedia", JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    showFormWithGuru(edit, data[0], null, data[1]);
                },
                error -> {
                    busy = false;
                    setStatus("Gagal memuat pilihan guru dan mata pelajaran.");
                    JOptionPane.showMessageDialog(this,
                        error.getMessage(),
                        "Gagal memuat data",
                        JOptionPane.ERROR_MESSAGE);
                }
            );
            return;
        }

        if (isNilaiForm()) {
            busy = true;
            setStatus("Memuat daftar siswa dan mata pelajaran...");

            ApiWorker.execute(
                () -> {
                    JsonElement siswa = SiejaApi.getInstance()
                        .client.get("/api/siswa");
                    JsonElement mapel = SiejaApi.getInstance()
                        .client.get("/api/mapel");

                    if (siswa == null || !siswa.isJsonArray()
                            || mapel == null || !mapel.isJsonArray()) {
                        throw new IllegalStateException(
                            "Format daftar siswa atau mata pelajaran tidak valid."
                        );
                    }

                    return new JsonArray[]{
                        siswa.getAsJsonArray(),
                        mapel.getAsJsonArray()
                    };
                },
                data -> {
                    busy = false;
                    showFormWithGuru(edit, null, data[0], data[1]);
                },
                error -> {
                    busy = false;
                    setStatus("Gagal memuat pilihan nilai.");
                    JOptionPane.showMessageDialog(this,
                        error.getMessage(),
                        "Gagal memuat data",
                        JOptionPane.ERROR_MESSAGE);
                }
            );
            return;
        }

        if (isKelasForm()) {
            busy = true;
            setStatus("Memuat daftar guru...");
            ApiWorker.execute(
                () -> SiejaApi.getInstance().client.get("/api/guru"),
                data -> {
                    busy = false;
                    if (data == null || !data.isJsonArray()) {
                        JOptionPane.showMessageDialog(this,
                            "Format daftar guru dari API tidak valid.",
                            "Gagal memuat guru", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    showFormWithGuru(edit, data.getAsJsonArray(), null, null);
                },
                error -> {
                    busy = false;
                    setStatus("Gagal memuat daftar guru.");
                    JOptionPane.showMessageDialog(this,
                        error.getMessage(), "Gagal memuat guru",
                        JOptionPane.ERROR_MESSAGE);
                }
            );
            return;
        }

        showFormWithGuru(edit, null, null, null);
    }

    private void showFormWithGuru(boolean edit, JsonArray guruData, JsonArray siswaData, JsonArray mapelData) {
        int selected = isNilaiForm()
            ? (studentDetailTable == null ? -1 : studentDetailTable.getSelectedRow())
            : table.getSelectedRow();
        if (edit && selected < 0) {
            JOptionPane.showMessageDialog(this,
                "Pilih data yang ingin diubah terlebih dahulu.");
            return;
        }

        JsonObject current = new JsonObject();

        if (edit && isNilaiForm()) {
            int modelRow = studentDetailTable.convertRowIndexToModel(selected);
            current = detailGradeRecords.get(modelRow);
        } else if (edit) {
            current = records.get(table.convertRowIndexToModel(selected));
        }

        JPanel form = new JPanel(
            new java.awt.GridLayout(editKeys.length, 2, 8, 8)
        );

        JComponent[] inputs = new JComponent[editKeys.length];

        for (int i = 0; i < editKeys.length; i++) {
            String key = editKeys[i];
            form.add(new JLabel(labelFor(key)));

            if (isKelasForm() && "wali_kelas".equals(key)) {
                JComboBox<GuruOption> combo = new JComboBox<>();
                combo.addItem(new GuruOption(null, "Tidak ada wali kelas"));

                if (guruData != null) {
                    for (JsonElement item : guruData) {
                        if (!item.isJsonObject()) continue;

                        JsonObject guru = item.getAsJsonObject();
                        if (!guru.has("id_guru") || !guru.has("nama")
                                || guru.get("id_guru").isJsonNull()
                                || guru.get("nama").isJsonNull()) {
                            continue;
                        }

                        combo.addItem(new GuruOption(
                            guru.get("id_guru").getAsLong(),
                            guru.get("nama").getAsString()
                        ));
                    }
                }

                if (edit && current.has("wali_kelas")
                        && !current.get("wali_kelas").isJsonNull()) {
                    long waliId = current.get("wali_kelas").getAsLong();

                    for (int j = 0; j < combo.getItemCount(); j++) {
                        GuruOption option = combo.getItemAt(j);
                        if (option.id != null && option.id == waliId) {
                            combo.setSelectedIndex(j);
                            break;
                        }
                    }
                }

                inputs[i] = combo;
            } else if (isAmpuMapelForm()
                    && ("id_guru".equals(key) || "id_mapel".equals(key))) {
                boolean pilihanGuru = "id_guru".equals(key);
                JsonArray options = pilihanGuru ? guruData : mapelData;

                JComboBox<LookupOption> combo = new JComboBox<>();
                combo.setPreferredSize(new Dimension(260, 28));

                if (options != null) {
                    for (JsonElement item : options) {
                        if (!item.isJsonObject()) continue;

                        JsonObject obj = item.getAsJsonObject();

                        if (!obj.has(key) || !obj.has("nama")
                                || obj.get(key).isJsonNull()
                                || obj.get("nama").isJsonNull()) {
                            continue;
                        }

                        combo.addItem(new LookupOption(
                            obj.get(key).getAsLong(),
                            obj.get("nama").getAsString()
                        ));
                    }
                }

                if (edit && current.has(key)
                        && !current.get(key).isJsonNull()) {
                    long currentId = current.get(key).getAsLong();

                    for (int j = 0; j < combo.getItemCount(); j++) {
                        LookupOption option = combo.getItemAt(j);

                        if (option.id != null && option.id == currentId) {
                            combo.setSelectedIndex(j);
                            break;
                        }
                    }
                }

                inputs[i] = combo;
            } else if (isNilaiForm() && "id_siswa".equals(key)) {
                String namaSiswa = selectedDetailStudentName;
                String kelasSiswa = selectedDetailClassName;

                JLabel identitasSiswa = new JLabel(
                    namaSiswa + (kelasSiswa == null || kelasSiswa.isEmpty()
                        ? "" : " (" + kelasSiswa + ")")
                );

                inputs[i] = identitasSiswa;
                form.add(identitasSiswa);
                continue;
            } else if (isNilaiForm() && "id_mapel".equals(key)) {

                boolean pilihanSiswa = "id_siswa".equals(key);
                JsonArray options = pilihanSiswa ? siswaData : mapelData;
                String idKey = pilihanSiswa ? "id_siswa" : "id_mapel";

                JComboBox<LookupOption> combo = new JComboBox<>();
                List<LookupOption> allOptions = new ArrayList<>();

                if (options != null) {
                    for (JsonElement item : options) {
                        if (!item.isJsonObject()) continue;

                        JsonObject obj = item.getAsJsonObject();

                        if (!obj.has(idKey) || !obj.has("nama")
                                || obj.get(idKey).isJsonNull()
                                || obj.get("nama").isJsonNull()) {
                            continue;
                        }

                        allOptions.add(new LookupOption(
                            obj.get(idKey).getAsLong(),
                            obj.get("nama").getAsString()
                        ));
                    }
                }

                LookupOption selectedOption = null;

                if (edit && current.has(key)
                        && !current.get(key).isJsonNull()) {
                    long currentId = current.get(key).getAsLong();

                    for (LookupOption option : allOptions) {
                        if (option.id != null && option.id == currentId) {
                            selectedOption = option;
                            break;
                        }
                    }
                }

                for (LookupOption option : allOptions) {
                    combo.addItem(option);
                }

                if (selectedOption != null) {
                    combo.setSelectedItem(selectedOption);
                }

                JTextField searchField = new JTextField();
                searchField.setToolTipText(
                    pilihanSiswa
                        ? "Ketik nama siswa untuk mencari..."
                        : "Ketik nama mata pelajaran untuk mencari..."
                );

                JPanel dropdownPanel = new JPanel(new BorderLayout(0, 5));
                dropdownPanel.add(searchField, BorderLayout.NORTH);
                dropdownPanel.add(combo, BorderLayout.CENTER);

                searchField.getDocument().addDocumentListener(
                    new DocumentListener() {
                        private void filterOptions() {
                            String keyword = searchField.getText()
                                .trim().toLowerCase(
                                    java.util.Locale.ROOT
                                );

                            LookupOption previous =
                                (LookupOption) combo.getSelectedItem();

                            combo.removeAllItems();

                            for (LookupOption option : allOptions) {
                                if (option.nama.toLowerCase(
                                        java.util.Locale.ROOT)
                                        .contains(keyword)) {
                                    combo.addItem(option);
                                }
                            }

                            if (previous != null) {
                                for (int j = 0;
                                        j < combo.getItemCount(); j++) {
                                    LookupOption option =
                                        combo.getItemAt(j);

                                    if (option.id.equals(previous.id)) {
                                        combo.setSelectedItem(option);
                                        break;
                                    }
                                }
                            }

                            if (combo.getItemCount() > 0) {
                                combo.setEnabled(true);
                            } else {
                                combo.setEnabled(false);
                            }

                            combo.setPopupVisible(
                                !keyword.isEmpty()
                                    && combo.getItemCount() > 0
                            );
                        }

                        @Override
                        public void insertUpdate(DocumentEvent e) {
                            filterOptions();
                        }

                        @Override
                        public void removeUpdate(DocumentEvent e) {
                            filterOptions();
                        }

                        @Override
                        public void changedUpdate(DocumentEvent e) {
                            filterOptions();
                        }
                    }
                );

                if (combo.getItemCount() == 0) {
                    combo.setEnabled(false);
                }

                inputs[i] = combo;

                if (pilihanSiswa) {
                    form.add(dropdownPanel);
                } else {
                    form.add(combo);
                }

                continue;
            } else {
                String value = current.has(key)
                        && !current.get(key).isJsonNull()
                    ? current.get(key).getAsString()
                    : "";

                inputs[i] = new JTextField(value, 18);
            }

            form.add(inputs[i]);
        }

        int result = JOptionPane.showConfirmDialog(
            this,
            form,
            edit ? "Ubah " + title : "Tambah " + title,
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) return;

        Map<String, Object> payload = new LinkedHashMap<>();

        for (int i = 0; i < editKeys.length; i++) {
            String key = editKeys[i];

            if (isKelasForm() && "wali_kelas".equals(key)) {
                @SuppressWarnings("unchecked")
                JComboBox<GuruOption> combo =
                    (JComboBox<GuruOption>) inputs[i];

                GuruOption option =
                    (GuruOption) combo.getSelectedItem();

                payload.put(key, option == null ? null : option.id);
                continue;
            }

            if (isAmpuMapelForm()
                    && ("id_guru".equals(key) || "id_mapel".equals(key))) {
                @SuppressWarnings("unchecked")
                JComboBox<LookupOption> combo =
                    (JComboBox<LookupOption>) inputs[i];

                LookupOption option =
                    (LookupOption) combo.getSelectedItem();

                if (option == null || option.id == null) {
                    JOptionPane.showMessageDialog(this,
                        "id_guru".equals(key)
                            ? "Pilih guru terlebih dahulu."
                            : "Pilih mata pelajaran terlebih dahulu.");
                    return;
                }

                payload.put(key, option.id);
                continue;
            }

            if (isNilaiForm() && "id_siswa".equals(key)) {
                Long siswaId = selectedManageStudentId;

                if (edit && current.has("id_siswa")
                        && !current.get("id_siswa").isJsonNull()) {
                    siswaId = current.get("id_siswa").getAsLong();
                }

                if (siswaId == null) {
                    JOptionPane.showMessageDialog(this,
                        "Identitas siswa tidak ditemukan.");
                    return;
                }

                payload.put(key, siswaId);
                continue;
            }

            if (isNilaiForm() && "id_mapel".equals(key)) {
                @SuppressWarnings("unchecked")
                JComboBox<LookupOption> combo =
                    (JComboBox<LookupOption>) inputs[i];

                LookupOption option =
                    (LookupOption) combo.getSelectedItem();

                if (option == null || option.id == null) {
                    JOptionPane.showMessageDialog(this,
                        "Pilih mata pelajaran terlebih dahulu.");
                    return;
                }

                payload.put(key, option.id);
                continue;
            }
            String value = ((JTextField) inputs[i]).getText().trim();

            if (value.isEmpty()) {
                payload.put(key, null);
                continue;
            }

            if (key.startsWith("id_") || key.equals("wali_kelas")) {
                try {
                    payload.put(key, Long.parseLong(value));
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this,
                        labelFor(key) + " harus berupa angka.");
                    return;
                }
            } else if (key.startsWith("nilai_")) {
                try {
                    double nilai = Double.parseDouble(value);

                    if (isNilaiForm()
                            && (Double.isNaN(nilai)
                                || Double.isInfinite(nilai)
                                || nilai < 0 || nilai > 100)) {
                        JOptionPane.showMessageDialog(this,
                            labelFor(key) + " harus berada di antara 0 sampai 100.");
                        return;
                    }

                    payload.put(key, nilai);
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this,
                        labelFor(key) + " harus berupa angka.");
                    return;
                }
            } else {
                payload.put(key, value);
            }
        }

        long id = edit && current.has(idField)
            ? current.get(idField).getAsLong()
            : -1;

        if (isAmpuMapelForm()) {
            long guruId = ((Number) payload.get("id_guru")).longValue();
            long mapelId = ((Number) payload.get("id_mapel")).longValue();

            for (JsonObject record : records) {
                if (!record.has("id_guru") || !record.has("id_mapel")
                        || record.get("id_guru").isJsonNull()
                        || record.get("id_mapel").isJsonNull()) {
                    continue;
                }

                boolean sameRecord = edit && record.has(idField)
                    && !record.get(idField).isJsonNull()
                    && record.get(idField).getAsLong() == id;

                if (!sameRecord
                        && record.get("id_guru").getAsLong() == guruId
                        && record.get("id_mapel").getAsLong() == mapelId) {
                    JOptionPane.showMessageDialog(this,
                        "Guru tersebut sudah mengampu mata pelajaran yang dipilih.",
                        "Data Sudah Ada",
                        JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
        }

        busy = true;
        setStatus("Menyimpan data...");

        ApiWorker.execute(
            () -> edit
                ? SiejaApi.getInstance().client.put(
                    endpoint + "?id=" + id, payload)
                : SiejaApi.getInstance().client.post(endpoint, payload),
            data -> {
                busy = false;
                JOptionPane.showMessageDialog(this,
                    "Data berhasil disimpan.");
                if (isNilaiForm()) {
                    reloadSelectedStudentGrades();
                } else {
                    loadData();
                }
            },
            error -> {
                busy = false;
                JOptionPane.showMessageDialog(this,
                    error.getMessage(),
                    "Gagal menyimpan",
                    JOptionPane.ERROR_MESSAGE);
                setStatus("Penyimpanan gagal.");
            }
        );
    }

    private static final class LookupOption {
        private final Long id;
        private final String nama;

        private LookupOption(Long id, String nama) {
            this.id = id;
            this.nama = nama;
        }

        @Override
        public String toString() {
            return nama;
        }
    }

    private static final class JadwalKelasOption {
        private final Long id;
        private final String nama;
        private final String namaWaliKelas;

        private JadwalKelasOption(
            Long id,
            String nama,
            String namaWaliKelas
        ) {
            this.id = id;
            this.nama = nama;
            this.namaWaliKelas = namaWaliKelas;
        }
    }

    private static final class GuruOption {
        private final Long id;
        private final String nama;

        private GuruOption(Long id, String nama) {
            this.id = id;
            this.nama = nama;
        }

        @Override
        public String toString() {
            return nama;
        }
    }
    private void showStudentGrades(Long idSiswa) {
        if (idSiswa == null) return;

        studentDetailModel = new javax.swing.table.DefaultTableModel(
            new Object[]{
                "Mata Pelajaran",
                "Tugas",
                "UTS",
                "UAS",
                "Nilai Akhir"
            },
            0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        selectedDetailStudentName = "Siswa";
        selectedDetailClassName = "";

        if (isNilaiForm()) {
            selectedManageStudentId = idSiswa;
            detailGradeRecords.clear();

            for (JsonObject siswa : siswaRecords) {
                if (!siswa.has("id_siswa")
                        || siswa.get("id_siswa").isJsonNull()
                        || siswa.get("id_siswa").getAsLong() != idSiswa.longValue()) {
                    continue;
                }

                if (siswa.has("nama") && !siswa.get("nama").isJsonNull()) {
                    selectedDetailStudentName = siswa.get("nama").getAsString();
                }

                if (siswa.has("nama_kelas") && !siswa.get("nama_kelas").isJsonNull()) {
                    selectedDetailClassName = siswa.get("nama_kelas").getAsString();
                }

                break;
            }
        }

        double totalNilai = 0;
        int jumlahNilai = 0;

        List<JsonObject> sourceGrades = isNilaiForm()
            ? nilaiRecords
            : records;

        for (JsonObject obj : sourceGrades) {
            if (!obj.has("id_siswa") || obj.get("id_siswa").isJsonNull()) {
                continue;
            }

            if (obj.get("id_siswa").getAsLong() != idSiswa.longValue()) {
                continue;
            }

            if (obj.has("nama_siswa") && !obj.get("nama_siswa").isJsonNull()) {
                selectedDetailStudentName = obj.get("nama_siswa").getAsString();
            }

            if (obj.has("nama_kelas") && !obj.get("nama_kelas").isJsonNull()) {
                selectedDetailClassName = obj.get("nama_kelas").getAsString();
            }

            if (isNilaiForm()) {
                detailGradeRecords.add(obj);
            }

            String nilaiAkhir = obj.has("nilai_akhir") && !obj.get("nilai_akhir").isJsonNull()
                ? obj.get("nilai_akhir").getAsString()
                : "";

            if (!nilaiAkhir.trim().isEmpty()) {
                try {
                    totalNilai += Double.parseDouble(nilaiAkhir);
                    jumlahNilai++;
                } catch (NumberFormatException ignored) {
                    // Nilai yang tidak valid tidak dihitung.
                }
            }

            studentDetailModel.addRow(new Object[]{
                obj.has("nama_mapel") && !obj.get("nama_mapel").isJsonNull()
                    ? obj.get("nama_mapel").getAsString() : "-",
                obj.has("nilai_tugas") && !obj.get("nilai_tugas").isJsonNull()
                    ? obj.get("nilai_tugas").getAsString() : "-",
                obj.has("nilai_uts") && !obj.get("nilai_uts").isJsonNull()
                    ? obj.get("nilai_uts").getAsString() : "-",
                obj.has("nilai_uas") && !obj.get("nilai_uas").isJsonNull()
                    ? obj.get("nilai_uas").getAsString() : "-",
                nilaiAkhir.isEmpty() ? "-" : nilaiAkhir
            });
        }
        if (studentDetailModel.getRowCount() == 0 && !isNilaiForm()) {
            JOptionPane.showMessageDialog(
                this,
                "Data nilai siswa tidak ditemukan.",
                "Detail Nilai",
                JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        double rataRata = jumlahNilai > 0 ? totalNilai / jumlahNilai : 0;

        java.text.DecimalFormat formatNilai =
            new java.text.DecimalFormat("0.00");

        JPanel detailPanel = new JPanel(new BorderLayout(0, 18));
        detailPanel.setOpaque(false);
        detailPanel.setBorder(
            javax.swing.BorderFactory.createEmptyBorder(8, 4, 8, 4)
        );

        // Header ringkas
        JPanel headerPanel = new JPanel(new BorderLayout(10, 0));
        headerPanel.setOpaque(false);

        JButton btnKembali = new JButton("Kembali");
        btnKembali.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btnKembali.setFocusPainted(false);
        btnKembali.setMargin(new Insets(5, 10, 5, 10));
        btnKembali.addActionListener(e -> {
            studentDetailVisible = false;
            contentCardLayout.show(contentCards, "DAFTAR_SISWA");
        });

        JLabel titleLabel = new JLabel("RAPOR NILAI SISWA");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        titleLabel.setForeground(PRIMARY_DARK);

        headerPanel.add(btnKembali, BorderLayout.WEST);
        headerPanel.add(titleLabel, BorderLayout.CENTER);

        // Identitas dan ringkasan dalam satu baris
        JPanel topInfoPanel = new JPanel(new GridLayout(1, 4, 12, 0));
        topInfoPanel.setOpaque(true);
        topInfoPanel.setBackground(SURFACE);
        topInfoPanel.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(7, 12, 7, 12)
            )
        );

        JLabel namaLabel = new JLabel(
            "<html><span style='color:#7D899A;font-size:10px'>NAMA SISWA</span> "
            + "<b>" + escapeHtml(selectedDetailStudentName) + "</b></html>"
        );
        namaLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        JLabel kelasLabel = new JLabel(
            "<html><span style='color:#7D899A;font-size:10px'>KELAS</span> "
            + "<b>" + escapeHtml(selectedDetailClassName) + "</b></html>"
        );
        kelasLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        JLabel averageLabel = new JLabel(
            "<html><span style='color:#7D899A;font-size:10px'>RATA-RATA</span> "
            + "<b style='color:#1E4E9B'>" + formatNilai.format(rataRata) + "</b></html>"
        );
        averageLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        JLabel subjectLabel = new JLabel(
            "<html><span style='color:#7D899A;font-size:10px'>JUMLAH MAPEL</span> "
            + "<b>" + studentDetailModel.getRowCount() + "</b></html>"
        );
        subjectLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        topInfoPanel.add(namaLabel);
        topInfoPanel.add(kelasLabel);
        topInfoPanel.add(averageLabel);
        topInfoPanel.add(subjectLabel);
        // Tabel nilai
        studentDetailTable = new JTable(studentDetailModel);
        studentDetailTable.setRowHeight(27);
        studentDetailTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        studentDetailTable.setAutoCreateRowSorter(true);
        studentDetailTable.getTableHeader().setFont(
            new Font("Segoe UI", Font.BOLD, 13)
        );
        studentDetailTable.getTableHeader().setBackground(HEADER);
        studentDetailTable.getTableHeader().setForeground(Color.WHITE);
        studentDetailTable.getTableHeader().setPreferredSize(new Dimension(0, 36));
        studentDetailTable.getTableHeader().setDefaultRenderer(
            new javax.swing.table.DefaultTableCellRenderer() {
                @Override
                public java.awt.Component getTableCellRendererComponent(
                    JTable table, Object value, boolean selected,
                    boolean focus, int row, int column
                ) {
                    JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, selected, focus, row, column
                    );
                    label.setFont(new Font("Segoe UI", Font.BOLD, 13));
                    label.setForeground(Color.WHITE);
                    label.setBackground(HEADER);
                    label.setHorizontalAlignment(SwingConstants.CENTER);
                    label.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
                    return label;
                }
            }
        );

        javax.swing.table.DefaultTableCellRenderer centerRenderer =
            new javax.swing.table.DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);

        for (int column = 0; column < studentDetailTable.getColumnCount(); column++) {
            studentDetailTable.getColumnModel()
                .getColumn(column).setCellRenderer(centerRenderer);
        }

        studentDetailTable.setSelectionBackground(SELECTED);
        studentDetailTable.setGridColor(BORDER);

        JScrollPane detailScroll = new JScrollPane(studentDetailTable);
        detailScroll.setBorder(
            javax.swing.BorderFactory.createLineBorder(BORDER)
        );

        JPanel tableSection = new JPanel(new BorderLayout(0, 10));
        tableSection.setOpaque(false);

        JLabel tableTitle = new JLabel("Rincian Nilai Mata Pelajaran");
        tableTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tableTitle.setForeground(TEXT);

        tableSection.add(tableTitle, BorderLayout.NORTH);
        tableSection.add(detailScroll, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new java.awt.FlowLayout(
            java.awt.FlowLayout.RIGHT, 8, 0
        ));
        actionPanel.setOpaque(false);

        if (isNilaiForm()) {
            JButton btnTambah = new JButton("Tambah Nilai");
            JButton btnUbah = new JButton("Ubah Nilai");
            JButton btnHapus = new JButton("Hapus Nilai");

            btnTambah.addActionListener(e -> showForm(false));
            btnUbah.addActionListener(e -> showForm(true));
            btnHapus.addActionListener(e -> deleteSelected());

            actionPanel.add(btnTambah);
            actionPanel.add(btnUbah);
            actionPanel.add(btnHapus);
        } else {
            JButton btnExport = new JButton("Ekspor CSV");
            btnExport.setFocusPainted(false);
            btnExport.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            btnExport.addActionListener(e -> exportStudentGradesCsv());

            JButton btnPrint = new JButton("Cetak / Simpan PDF");
            btnPrint.setFocusPainted(false);
            btnPrint.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            btnPrint.addActionListener(e -> cetakRaporLengkap(rataRata));

            actionPanel.add(btnExport);
            actionPanel.add(btnPrint);
        }

        JPanel centerPanel = new JPanel(new BorderLayout(0, 7));
        centerPanel.setOpaque(false);

        centerPanel.add(topInfoPanel, BorderLayout.NORTH);
        centerPanel.add(tableSection, BorderLayout.CENTER);

        detailPanel.add(headerPanel, BorderLayout.NORTH);
        detailPanel.add(centerPanel, BorderLayout.CENTER);
        detailPanel.add(actionPanel, BorderLayout.SOUTH);
        contentCards.add(detailPanel, "DETAIL_SISWA");
        studentDetailVisible = true;
        contentCardLayout.show(contentCards, "DETAIL_SISWA");
        contentCards.revalidate();
        contentCards.repaint();
    }

    private void reloadSelectedStudentGrades() {
        Long studentId = selectedManageStudentId;

        if (studentId == null) {
            loadData();
            return;
        }

        busy = true;
        setStatus("Memuat ulang nilai siswa...");

        ApiWorker.execute(
            () -> {
                JsonElement response =
                    SiejaApi.getInstance().client.get("/api/nilai-siswa");

                if (response == null || !response.isJsonArray()) {
                    throw new IllegalStateException(
                        "Respons daftar nilai tidak valid."
                    );
                }

                return response.getAsJsonArray();
            },
            data -> {
                busy = false;
                nilaiRecords.clear();

                for (JsonElement item : data) {
                    if (item != null && item.isJsonObject()) {
                        nilaiRecords.add(item.getAsJsonObject());
                    }
                }

                showStudentGrades(studentId);
                setStatus("Data nilai siswa berhasil diperbarui.");
            },
            error -> {
                busy = false;
                JOptionPane.showMessageDialog(
                    this,
                    error.getMessage(),
                    "Gagal memuat nilai",
                    JOptionPane.ERROR_MESSAGE
                );
                setStatus("Gagal memuat ulang nilai siswa.");
            }
        );
    }
    private JPanel createStudentSummaryCard(
        String title,
        String value,
        String description
    ) {
        JPanel card = new JPanel();
        card.setLayout(new javax.swing.BoxLayout(
            card, javax.swing.BoxLayout.Y_AXIS
        ));
        card.setBackground(SURFACE);
        card.setBorder(
            javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(BORDER),
                javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14)
            )
        );

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 10));
        titleLabel.setForeground(MUTED);

        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 19));
        valueLabel.setForeground(PRIMARY);

        JLabel descriptionLabel = new JLabel(description);
        descriptionLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        descriptionLabel.setForeground(MUTED);

        card.add(titleLabel);
        card.add(javax.swing.Box.createVerticalStrut(9));
        card.add(valueLabel);
        card.add(javax.swing.Box.createVerticalStrut(5));
        card.add(descriptionLabel);

        return card;
    }

    private String escapeHtml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
    }

    private void cetakRaporLengkap(double rataRata) {
        if (studentDetailModel == null || studentDetailModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(
                this,
                "Tidak ada data nilai untuk dicetak.",
                "Cetak Rapor",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        try {
            String safeName = selectedDetailStudentName
                .replaceAll("[\\\\/:*?\"<>|]", "_").trim();

            String safeClass = selectedDetailClassName
                .replaceAll("[\\\\/:*?\"<>|]", "_").trim();

            String fileName = "Rapor_" + safeName + "_Kelas_" + safeClass;

            PrinterJob job = PrinterJob.getPrinterJob();
            job.setJobName(fileName);

            PageFormat pageFormat = job.defaultPage();
            pageFormat.setOrientation(PageFormat.PORTRAIT);

            job.setPrintable((graphics, format, pageIndex) -> {
                int totalRows = studentDetailModel.getRowCount();
                int totalColumns = studentDetailModel.getColumnCount();

                Graphics2D g2 = (Graphics2D) graphics.create();

                try {
                    g2.translate(
                        format.getImageableX(),
                        format.getImageableY()
                    );

                    double pageWidth = format.getImageableWidth();
                    double pageHeight = format.getImageableHeight();

                    int margin = 8;
                    int rowHeight = 25;
                    int tableHeaderHeight = 30;

                    int firstHeaderHeight = 175;
                    int nextHeaderHeight = 55;

                    int firstCapacity = Math.max(
                        1,
                        (int) ((pageHeight - firstHeaderHeight - tableHeaderHeight - margin) / rowHeight)
                    );

                    int nextCapacity = Math.max(
                        1,
                        (int) ((pageHeight - nextHeaderHeight - tableHeaderHeight - margin) / rowHeight)
                    );

                    int startRow;

                    if (pageIndex == 0) {
                        startRow = 0;
                    } else {
                        startRow = firstCapacity +
                            (pageIndex - 1) * nextCapacity;
                    }

                    if (startRow >= totalRows) {
                        return Printable.NO_SUCH_PAGE;
                    }

                    int capacity = pageIndex == 0
                        ? firstCapacity : nextCapacity;

                    int endRow = Math.min(totalRows, startRow + capacity);

                    g2.setColor(Color.BLACK);
                    g2.setFont(new Font("Serif", Font.BOLD, 19));

                    int y = 25;

                    if (pageIndex == 0) {
                        String title = "RAPOR NILAI SISWA";
                        java.awt.FontMetrics titleMetrics = g2.getFontMetrics();

                        g2.drawString(
                            title,
                            (float) ((pageWidth - titleMetrics.stringWidth(title)) / 2),
                            y
                        );

                        y += 22;

                        g2.setFont(new Font("Serif", Font.PLAIN, 10));
                        String subtitle = "LAPORAN HASIL BELAJAR";
                        java.awt.FontMetrics subtitleMetrics = g2.getFontMetrics();

                        g2.drawString(
                            subtitle,
                            (float) ((pageWidth - subtitleMetrics.stringWidth(subtitle)) / 2),
                            y
                        );

                        y += 28;

                        g2.setFont(new Font("Serif", Font.PLAIN, 11));

                        g2.drawString("Nama Siswa", margin, y);
                        g2.drawString(": " + selectedDetailStudentName, 145, y);
                        y += 19;

                        g2.drawString("Kelas", margin, y);
                        g2.drawString(": " + selectedDetailClassName, 145, y);
                        y += 19;

                        g2.drawString("Rata-rata Nilai Akhir", margin, y);
                        g2.drawString(
                            ": " + String.format(java.util.Locale.US, "%.2f", rataRata),
                            145,
                            y
                        );
                        y += 19;

                        g2.drawString("Jumlah Mata Pelajaran", margin, y);
                        g2.drawString(": " + totalRows, 145, y);
                        y += 25;

                        g2.setFont(new Font("Serif", Font.BOLD, 11));
                        g2.drawString("DAFTAR NILAI MATA PELAJARAN", margin, y);
                        y += 12;

                    } else {
                        g2.setFont(new Font("Serif", Font.BOLD, 13));
                        g2.drawString(
                            "RAPOR NILAI SISWA - " + selectedDetailStudentName,
                            margin,
                            y
                        );
                        y += 25;
                    }

                    double[] weights = new double[totalColumns];
                    double totalWeight = 0;

                    for (int col = 0; col < totalColumns; col++) {
                        String columnName = studentDetailModel
                            .getColumnName(col).toLowerCase();

                        if (columnName.contains("mapel")) {
                            weights[col] = 3.0;
                        } else {
                            weights[col] = 1.0;
                        }

                        totalWeight += weights[col];
                    }

                    int[] columnWidths = new int[totalColumns];
                    int usedWidth = 0;

                    for (int col = 0; col < totalColumns; col++) {
                        columnWidths[col] = (int) (
                            pageWidth * weights[col] / totalWeight
                        );
                        usedWidth += columnWidths[col];
                    }

                    columnWidths[totalColumns - 1] +=
                        (int) pageWidth - usedWidth;

                    g2.setFont(new Font("Serif", Font.BOLD, 9));
                    g2.setColor(new Color(225, 232, 242));

                    int x = 0;

                    for (int col = 0; col < totalColumns; col++) {
                        g2.fillRect(x, y, columnWidths[col], tableHeaderHeight);
                        g2.setColor(Color.BLACK);
                        g2.drawRect(x, y, columnWidths[col], tableHeaderHeight);

                        String header = studentDetailModel.getColumnName(col);
                        g2.drawString(header, x + 5, y + 19);

                        g2.setColor(new Color(225, 232, 242));
                        x += columnWidths[col];
                    }

                    y += tableHeaderHeight;
                    g2.setFont(new Font("Serif", Font.PLAIN, 9));

                    for (int row = startRow; row < endRow; row++) {
                        x = 0;

                        for (int col = 0; col < totalColumns; col++) {
                            g2.setColor(Color.BLACK);
                            g2.drawRect(x, y, columnWidths[col], rowHeight);

                            Object value = studentDetailModel.getValueAt(row, col);
                            String text = value == null ? "" : value.toString();

                            java.awt.FontMetrics metrics = g2.getFontMetrics();
                            int maxWidth = columnWidths[col] - 10;

                            while (text.length() > 1 &&
                                metrics.stringWidth(text) > maxWidth) {
                                text = text.substring(0, text.length() - 1);
                            }

                            if (!text.equals(String.valueOf(value))) {
                                text = text.substring(
                                    0,
                                    Math.max(0, text.length() - 1)
                                ) + "...";
                            }

                            g2.drawString(text, x + 5, y + 16);
                            x += columnWidths[col];
                        }

                        y += rowHeight;
                    }

                    g2.setFont(new Font("Serif", Font.ITALIC, 8));
                    g2.drawString(
                        "Halaman " + (pageIndex + 1),
                        (float) (pageWidth - 55),
                        (float) (pageHeight - 5)
                    );

                    return Printable.PAGE_EXISTS;

                } finally {
                    g2.dispose();
                }
            }, pageFormat);

            if (job.printDialog()) {
                job.print();
            }

        } catch (java.awt.print.PrinterException ex) {
            JOptionPane.showMessageDialog(
                this,
                "Gagal mencetak rapor: " + ex.getMessage(),
                "Cetak Rapor",
                JOptionPane.ERROR_MESSAGE
            );
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                this,
                "Terjadi kesalahan saat menyiapkan rapor: " + ex.getMessage(),
                "Cetak Rapor",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }
    private void exportStudentGradesCsv() {
        if (studentDetailModel == null || studentDetailModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(
                this,
                "Tidak ada data nilai untuk diekspor.",
                "Ekspor CSV",
                JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
        chooser.setDialogTitle("Simpan Rapor Nilai Siswa");
        chooser.setSelectedFile(new java.io.File(
            "Rapor_Nilai_" + selectedDetailStudentName.replaceAll("[^a-zA-Z0-9_-]", "_") + ".csv"
        ));

        if (chooser.showSaveDialog(this) != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }

        java.io.File outputFile = chooser.getSelectedFile();

        if (!outputFile.getName().toLowerCase().endsWith(".csv")) {
            outputFile = new java.io.File(outputFile.getAbsolutePath() + ".csv");
        }

        try (
            java.io.PrintWriter writer = new java.io.PrintWriter(
                new java.io.OutputStreamWriter(
                    new java.io.FileOutputStream(outputFile),
                    java.nio.charset.StandardCharsets.UTF_8
                )
            )
        ) {
            writer.println("RAPOR NILAI SISWA");
            writer.println("Nama Siswa;" + csvEscape(selectedDetailStudentName));
            writer.println("Kelas;" + csvEscape(selectedDetailClassName));
            writer.println();

            for (int column = 0; column < studentDetailModel.getColumnCount(); column++) {
                if (column > 0) writer.print(";");
                writer.print(csvEscape(
                    studentDetailModel.getColumnName(column)
                ));
            }
            writer.println();

            for (int row = 0; row < studentDetailModel.getRowCount(); row++) {
                for (int column = 0; column < studentDetailModel.getColumnCount(); column++) {
                    if (column > 0) writer.print(";");
                    writer.print(csvEscape(
                        String.valueOf(studentDetailModel.getValueAt(row, column))
                    ));
                }
                writer.println();
            }

            JOptionPane.showMessageDialog(
                this,
                "Rapor berhasil diekspor:\n" + outputFile.getAbsolutePath(),
                "Ekspor Berhasil",
                JOptionPane.INFORMATION_MESSAGE
            );
        } catch (java.io.IOException ex) {
            JOptionPane.showMessageDialog(
                this,
                "Gagal mengekspor rapor: " + ex.getMessage(),
                "Ekspor CSV",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private String csvEscape(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
    private void deleteSelected() {
        if (endpoint == null) return;

        if (isNilaiForm()) {
            if (studentDetailTable == null) {
                JOptionPane.showMessageDialog(this,
                    "Tabel detail nilai belum tersedia.");
                return;
            }

            int selectedDetail = studentDetailTable.getSelectedRow();

            if (selectedDetail < 0) {
                JOptionPane.showMessageDialog(this,
                    "Pilih nilai yang ingin dihapus terlebih dahulu.");
                return;
            }

            int modelRow = studentDetailTable.convertRowIndexToModel(
                selectedDetail
            );

            if (modelRow < 0 || modelRow >= detailGradeRecords.size()) {
                JOptionPane.showMessageDialog(this,
                    "Data nilai yang dipilih tidak ditemukan.");
                return;
            }

            JsonObject selectedGrade = detailGradeRecords.get(modelRow);

            if (!selectedGrade.has("id_nilai")
                    || selectedGrade.get("id_nilai").isJsonNull()) {
                JOptionPane.showMessageDialog(this,
                    "ID nilai tidak ditemukan.");
                return;
            }

            long gradeId = selectedGrade.get("id_nilai").getAsLong();

            int confirm = JOptionPane.showConfirmDialog(
                this,
                "Yakin ingin menghapus nilai mata pelajaran ini?",
                "Konfirmasi Hapus Nilai",
                JOptionPane.YES_NO_OPTION
            );

            if (confirm != JOptionPane.YES_OPTION) return;

            busy = true;
            setStatus("Menghapus nilai siswa...");

            ApiWorker.execute(
                () -> SiejaApi.getInstance().client.delete(
                    endpoint + "?id=" + gradeId
                ),
                data -> {
                    busy = false;
                    JOptionPane.showMessageDialog(this,
                        "Nilai berhasil dihapus.");
                    reloadSelectedStudentGrades();
                },
                error -> {
                    busy = false;
                    JOptionPane.showMessageDialog(
                        this,
                        error.getMessage(),
                        "Gagal menghapus nilai",
                        JOptionPane.ERROR_MESSAGE
                    );
                    setStatus("Penghapusan nilai gagal.");
                }
            );

            return;
        }
        int selected = table.getSelectedRow();
        if (selected < 0) { JOptionPane.showMessageDialog(this, "Pilih data yang ingin dihapus."); return; }
        JsonObject current = records.get(table.convertRowIndexToModel(selected));
        if (!current.has(idField)) { JOptionPane.showMessageDialog(this, "ID data tidak ditemukan pada respons API."); return; }
        int confirm = JOptionPane.showConfirmDialog(this, "Yakin ingin menghapus data terpilih?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        long id = current.get(idField).getAsLong();
        busy = true;
        ApiWorker.execute(() -> SiejaApi.getInstance().client.delete(endpoint + "?id=" + id),
            data -> { busy=false; JOptionPane.showMessageDialog(this, "Data berhasil dihapus."); loadData(); },
            error -> { busy=false; JOptionPane.showMessageDialog(this, error.getMessage(), "Gagal menghapus", JOptionPane.ERROR_MESSAGE); });
    }

    private static boolean hasLookupItems(JsonArray array, String idKey) {
        if (array == null) return false;

        for (JsonElement item : array) {
            if (!item.isJsonObject()) continue;

            JsonObject obj = item.getAsJsonObject();

            if (obj.has(idKey) && !obj.get(idKey).isJsonNull()
                    && obj.has("nama") && !obj.get("nama").isJsonNull()) {
                return true;
            }
        }

        return false;
    }

    private String labelFor(String key) {
        if (isAmpuMapelForm() && "id_guru".equals(key)) return "Nama Guru";
        if ("id_siswa".equals(key)) return "Nama Siswa";
        if ("id_mapel".equals(key)) return "Mata Pelajaran";

        return key.replace("id_", "ID ").replace('_', ' ').toUpperCase();
    }

    private boolean matchesCurrentSearch(int row) {
        if (currentSearchText == null || currentSearchText.trim().isEmpty()) {
            return true;
        }

        String keyword = currentSearchText.trim().toLowerCase(
            java.util.Locale.ROOT
        );

        for (int c = 0; c < tableModel.getColumnCount(); c++) {
            Object value = tableModel.getValueAt(row, c);

            if (value != null && value.toString().toLowerCase(
                    java.util.Locale.ROOT
                ).contains(keyword)) {
                return true;
            }
        }

        return false;
    }

    private void exportSiswaPdf() {
        if (!isLaporanSiswa()) {
            return;
        }

        java.util.List<Integer> rows = new java.util.ArrayList<>();

        for (int r = 0; r < tableModel.getRowCount(); r++) {
            if (!matchesCurrentSearch(r)) {
                continue;
            }

            String namaKelas = String.valueOf(
                tableModel.getValueAt(r, 2)
            ).trim();

            if (!selectedClassName.isEmpty()
                    && !selectedClassName.equalsIgnoreCase(namaKelas)) {
                continue;
            }

            rows.add(r);
        }

        if (rows.isEmpty()) {
            JOptionPane.showMessageDialog(
                this,
                "Tidak ada data siswa yang cocok dengan filter.",
                "Ekspor PDF",
                JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        // Urutkan kelas A-Z, lalu nama siswa A-Z.
        rows.sort((a, b) -> {
            String kelasA = String.valueOf(tableModel.getValueAt(a, 2));
            String kelasB = String.valueOf(tableModel.getValueAt(b, 2));

            int hasilKelas = String.CASE_INSENSITIVE_ORDER.compare(
                kelasA, kelasB
            );

            if (hasilKelas != 0) {
                return hasilKelas;
            }

            String namaA = String.valueOf(tableModel.getValueAt(a, 1));
            String namaB = String.valueOf(tableModel.getValueAt(b, 1));

            return String.CASE_INSENSITIVE_ORDER.compare(namaA, namaB);
        });

        javax.swing.JFileChooser chooser =
            new javax.swing.JFileChooser();

        chooser.setDialogTitle("Simpan PDF Daftar Siswa");
        String namaFile = selectedClassName.isEmpty()
            ? "Daftar_Siswa_Semua_Kelas.pdf"
            : "Daftar_Siswa_Kelas_"
                + selectedClassName.replaceAll("[^a-zA-Z0-9_-]", "_")
                + ".pdf";

        chooser.setSelectedFile(new java.io.File(namaFile));

        if (chooser.showSaveDialog(this)
                != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }

        java.io.File output = chooser.getSelectedFile();

        if (!output.getName().toLowerCase(
                java.util.Locale.ROOT
            ).endsWith(".pdf")) {
            output = new java.io.File(
                output.getParentFile(),
                output.getName() + ".pdf"
            );
        }

        if (output.exists()) {
            int pilihan = JOptionPane.showConfirmDialog(
                this,
                "File sudah ada. Apakah ingin menggantinya?",
                "Konfirmasi Timpa File",
                JOptionPane.YES_NO_OPTION
            );

            if (pilihan != JOptionPane.YES_OPTION) {
                return;
            }
        }

        org.openpdf.text.Document document = null;
        java.io.FileOutputStream stream = null;

        try {
            document = new org.openpdf.text.Document(
                org.openpdf.text.PageSize.A4,
                40, 40, 45, 40
            );

            stream = new java.io.FileOutputStream(output);

            org.openpdf.text.pdf.PdfWriter.getInstance(
                document,
                stream
            );

            document.open();

            org.openpdf.text.Font titleFont =
                new org.openpdf.text.Font(
                    org.openpdf.text.Font.HELVETICA,
                    18,
                    org.openpdf.text.Font.BOLD,
                    new java.awt.Color(30, 65, 120)
                );

            org.openpdf.text.Font subtitleFont =
                new org.openpdf.text.Font(
                    org.openpdf.text.Font.HELVETICA,
                    10,
                    org.openpdf.text.Font.NORMAL,
                    new java.awt.Color(90, 100, 115)
                );

            org.openpdf.text.Font infoFont =
                new org.openpdf.text.Font(
                    org.openpdf.text.Font.HELVETICA,
                    9,
                    org.openpdf.text.Font.NORMAL,
                    new java.awt.Color(90, 100, 115)
                );

            org.openpdf.text.Font headerFont =
                new org.openpdf.text.Font(
                    org.openpdf.text.Font.HELVETICA,
                    9,
                    org.openpdf.text.Font.BOLD,
                    java.awt.Color.WHITE
                );

            org.openpdf.text.Font bodyFont =
                new org.openpdf.text.Font(
                    org.openpdf.text.Font.HELVETICA,
                    9,
                    org.openpdf.text.Font.NORMAL,
                    new java.awt.Color(40, 48, 60)
                );

            org.openpdf.text.Paragraph heading =
                new org.openpdf.text.Paragraph(
                    "DAFTAR SISWA",
                    titleFont
                );

            heading.setAlignment(
                org.openpdf.text.Element.ALIGN_CENTER
            );
            heading.setSpacingAfter(5);
            document.add(heading);

            org.openpdf.text.Paragraph subtitle =
                new org.openpdf.text.Paragraph(
                    "LAPORAN DATA PESERTA DIDIK",
                    subtitleFont
                );

            subtitle.setAlignment(
                org.openpdf.text.Element.ALIGN_CENTER
            );
            subtitle.setSpacingAfter(16);
            document.add(subtitle);

            String tanggalCetak =
                new java.text.SimpleDateFormat(
                    "dd MMMM yyyy",
                    new java.util.Locale("id", "ID")
                ).format(new java.util.Date());

            String keteranganKelas = selectedClassName.isEmpty()
                ? "Semua Kelas"
                : "Kelas: " + selectedClassName;

            org.openpdf.text.Paragraph info =
                new org.openpdf.text.Paragraph(
                    "Jumlah Siswa: " + rows.size()
                    + "     " + keteranganKelas
                    + "     Tanggal Cetak: " + tanggalCetak,
                    infoFont
                );

            info.setSpacingAfter(12);
            document.add(info);

            org.openpdf.text.pdf.PdfPTable pdfTable =
                new org.openpdf.text.pdf.PdfPTable(4);

            pdfTable.setWidthPercentage(100);
            pdfTable.setWidths(
                new float[]{0.8f, 2.5f, 4.5f, 2.5f}
            );
            pdfTable.setHeaderRows(1);

            String[] headers = {
                "No.",
                "NISN",
                "Nama Siswa",
                "Nama Kelas"
            };

            for (String header : headers) {
                org.openpdf.text.pdf.PdfPCell cell =
                    new org.openpdf.text.pdf.PdfPCell(
                        new org.openpdf.text.Phrase(
                            header,
                            headerFont
                        )
                    );

                cell.setBackgroundColor(
                    new java.awt.Color(35, 75, 135)
                );
                cell.setHorizontalAlignment(
                    org.openpdf.text.Element.ALIGN_CENTER
                );
                cell.setVerticalAlignment(
                    org.openpdf.text.Element.ALIGN_MIDDLE
                );
                cell.setPadding(9);
                cell.setBorderColor(
                    new java.awt.Color(210, 220, 235)
                );

                pdfTable.addCell(cell);
            }

            int nomor = 0;

            for (Integer r : rows) {
                nomor++;

                Object[] values = {
                    nomor,
                    tableModel.getValueAt(r, 0),
                    tableModel.getValueAt(r, 1),
                    tableModel.getValueAt(r, 2)
                };

                for (int c = 0; c < values.length; c++) {
                    String value = values[c] == null
                        ? "-"
                        : values[c].toString();

                    org.openpdf.text.pdf.PdfPCell cell =
                        new org.openpdf.text.pdf.PdfPCell(
                            new org.openpdf.text.Phrase(
                                value,
                                bodyFont
                            )
                        );

                    cell.setPadding(8);
                    cell.setVerticalAlignment(
                        org.openpdf.text.Element.ALIGN_MIDDLE
                    );
                    cell.setBorderColor(
                        new java.awt.Color(220, 226, 235)
                    );

                    if (nomor % 2 == 0) {
                        cell.setBackgroundColor(
                            new java.awt.Color(240, 245, 252)
                        );
                    } else {
                        cell.setBackgroundColor(
                            java.awt.Color.WHITE
                        );
                    }

                    if (c == 0) {
                        cell.setHorizontalAlignment(
                            org.openpdf.text.Element.ALIGN_CENTER
                        );
                    }

                    pdfTable.addCell(cell);
                }
            }

            document.add(pdfTable);
            document.close();
            document = null;
            stream.close();
            stream = null;

            JOptionPane.showMessageDialog(
                this,
                "PDF daftar siswa berhasil dibuat:\n"
                    + output.getAbsolutePath(),
                "Ekspor PDF Berhasil",
                JOptionPane.INFORMATION_MESSAGE
            );

        } catch (Exception ex) {
            ex.printStackTrace();

            JOptionPane.showMessageDialog(
                this,
                "Gagal membuat PDF daftar siswa:\n"
                    + ex.getMessage(),
                "Ekspor PDF",
                JOptionPane.ERROR_MESSAGE
            );

        } finally {
            if (document != null && document.isOpen()) {
                document.close();
            }

            if (stream != null) {
                try {
                    stream.close();
                } catch (java.io.IOException ignored) {
                }
            }
        }
    }
    private void exportGuruPdf() {
        if (!"Cetak Daftar Guru".equals(title)) {
            return;
        }

        int jumlahData = 0;

        for (int r = 0; r < tableModel.getRowCount(); r++) {
            if (matchesCurrentSearch(r)) {
                jumlahData++;
            }
        }

        if (jumlahData == 0) {
            JOptionPane.showMessageDialog(
                this,
                "Tidak ada data guru untuk diekspor.",
                "Ekspor PDF",
                JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        javax.swing.JFileChooser chooser =
            new javax.swing.JFileChooser();

        chooser.setDialogTitle("Simpan PDF Daftar Guru");
        chooser.setSelectedFile(
            new java.io.File("Daftar_Guru.pdf")
        );

        if (chooser.showSaveDialog(this)
                != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }

        java.io.File output = chooser.getSelectedFile();

        if (!output.getName().toLowerCase(
                java.util.Locale.ROOT
            ).endsWith(".pdf")) {
            output = new java.io.File(
                output.getParentFile(),
                output.getName() + ".pdf"
            );
        }

        if (output.exists()) {
            int pilihan = JOptionPane.showConfirmDialog(
                this,
                "File sudah ada. Apakah ingin menggantinya?",
                "Konfirmasi Timpa File",
                JOptionPane.YES_NO_OPTION
            );

            if (pilihan != JOptionPane.YES_OPTION) {
                return;
            }
        }

        org.openpdf.text.Document document = null;

        try {
            document = new org.openpdf.text.Document(
                org.openpdf.text.PageSize.A4,
                40, 40, 45, 40
            );

            java.io.FileOutputStream stream =
                new java.io.FileOutputStream(output);

            org.openpdf.text.pdf.PdfWriter.getInstance(
                document,
                stream
            );

            document.open();

            org.openpdf.text.Font titleFont =
                new org.openpdf.text.Font(
                    org.openpdf.text.Font.HELVETICA,
                    18,
                    org.openpdf.text.Font.BOLD,
                    new java.awt.Color(30, 65, 120)
                );

            org.openpdf.text.Font subtitleFont =
                new org.openpdf.text.Font(
                    org.openpdf.text.Font.HELVETICA,
                    10,
                    org.openpdf.text.Font.NORMAL,
                    new java.awt.Color(90, 100, 115)
                );

            org.openpdf.text.Font infoFont =
                new org.openpdf.text.Font(
                    org.openpdf.text.Font.HELVETICA,
                    9,
                    org.openpdf.text.Font.NORMAL,
                    new java.awt.Color(90, 100, 115)
                );

            org.openpdf.text.Font headerFont =
                new org.openpdf.text.Font(
                    org.openpdf.text.Font.HELVETICA,
                    9,
                    org.openpdf.text.Font.BOLD,
                    java.awt.Color.WHITE
                );

            org.openpdf.text.Font bodyFont =
                new org.openpdf.text.Font(
                    org.openpdf.text.Font.HELVETICA,
                    9,
                    org.openpdf.text.Font.NORMAL,
                    new java.awt.Color(40, 48, 60)
                );

            org.openpdf.text.Paragraph heading =
                new org.openpdf.text.Paragraph(
                    "DAFTAR GURU",
                    titleFont
                );

            heading.setAlignment(
                org.openpdf.text.Element.ALIGN_CENTER
            );
            heading.setSpacingAfter(5);
            document.add(heading);

            org.openpdf.text.Paragraph subtitle =
                new org.openpdf.text.Paragraph(
                    "LAPORAN DATA TENAGA PENDIDIK",
                    subtitleFont
                );

            subtitle.setAlignment(
                org.openpdf.text.Element.ALIGN_CENTER
            );
            subtitle.setSpacingAfter(16);
            document.add(subtitle);

            String tanggalCetak =
                new java.text.SimpleDateFormat(
                    "dd MMMM yyyy",
                    new java.util.Locale("id", "ID")
                ).format(new java.util.Date());

            org.openpdf.text.Paragraph info =
                new org.openpdf.text.Paragraph(
                    "Jumlah Guru: " + jumlahData
                    + "                         Tanggal Cetak: "
                    + tanggalCetak,
                    infoFont
                );

            info.setSpacingAfter(12);
            document.add(info);

            org.openpdf.text.pdf.PdfPTable pdfTable =
                new org.openpdf.text.pdf.PdfPTable(4);

            pdfTable.setWidthPercentage(100);
            pdfTable.setWidths(
                new float[]{0.8f, 2.5f, 4.5f, 2.0f}
            );
            pdfTable.setHeaderRows(1);
            pdfTable.setSpacingBefore(5);

            String[] headers = {
                "No.",
                "NIP",
                "Nama Guru",
                "Jenis Kelamin"
            };

            for (String header : headers) {
                org.openpdf.text.pdf.PdfPCell cell =
                    new org.openpdf.text.pdf.PdfPCell(
                        new org.openpdf.text.Phrase(
                            header,
                            headerFont
                        )
                    );

                cell.setBackgroundColor(
                    new java.awt.Color(35, 75, 135)
                );
                cell.setHorizontalAlignment(
                    org.openpdf.text.Element.ALIGN_CENTER
                );
                cell.setVerticalAlignment(
                    org.openpdf.text.Element.ALIGN_MIDDLE
                );
                cell.setPadding(9);
                cell.setBorderColor(
                    new java.awt.Color(210, 220, 235)
                );

                pdfTable.addCell(cell);
            }

            int nomorBaris = 0;

            for (int r = 0; r < tableModel.getRowCount(); r++) {
                if (!matchesCurrentSearch(r)) {
                    continue;
                }

                nomorBaris++;

                Object[] values = {
                    nomorBaris,
                    tableModel.getValueAt(r, 0),
                    tableModel.getValueAt(r, 1),
                    tableModel.getValueAt(r, 2)
                };

                for (int c = 0; c < values.length; c++) {
                    String text = values[c] == null
                        ? "-"
                        : values[c].toString();

                    org.openpdf.text.pdf.PdfPCell cell =
                        new org.openpdf.text.pdf.PdfPCell(
                            new org.openpdf.text.Phrase(
                                text,
                                bodyFont
                            )
                        );

                    cell.setPadding(8);
                    cell.setVerticalAlignment(
                        org.openpdf.text.Element.ALIGN_MIDDLE
                    );
                    cell.setBorderColor(
                        new java.awt.Color(220, 226, 235)
                    );
                    cell.setBorderWidth(0.6f);

                    if (nomorBaris % 2 == 0) {
                        cell.setBackgroundColor(
                            new java.awt.Color(240, 245, 252)
                        );
                    } else {
                        cell.setBackgroundColor(
                            java.awt.Color.WHITE
                        );
                    }

                    if (c == 0 || c == 3) {
                        cell.setHorizontalAlignment(
                            org.openpdf.text.Element.ALIGN_CENTER
                        );
                    }

                    pdfTable.addCell(cell);
                }
            }

            document.add(pdfTable);

            document.close();
            document = null;
            stream.close();

            JOptionPane.showMessageDialog(
                this,
                "PDF daftar guru berhasil dibuat:\n"
                    + output.getAbsolutePath(),
                "Ekspor PDF Berhasil",
                JOptionPane.INFORMATION_MESSAGE
            );

        } catch (Exception ex) {
            ex.printStackTrace();

            JOptionPane.showMessageDialog(
                this,
                "Gagal membuat PDF daftar guru:\n"
                    + ex.getMessage(),
                "Ekspor PDF",
                JOptionPane.ERROR_MESSAGE
            );

        } finally {
            if (document != null && document.isOpen()) {
                document.close();
            }
        }
    }
    private void exportCsv() {
        int matchingRows = 0;

        for (int r = 0; r < tableModel.getRowCount(); r++) {
            if (matchesCurrentSearch(r)) {
                matchingRows++;
            }
        }

        if (matchingRows == 0) {
            JOptionPane.showMessageDialog(
                this,
                "Tidak ada data yang cocok dengan filter untuk diekspor."
            );
            return;
        }

        javax.swing.JFileChooser chooser =
            new javax.swing.JFileChooser();

        chooser.setSelectedFile(
            new java.io.File(
                "laporan-" + title.toLowerCase().replace(' ', '-') + ".csv"
            )
        );

        if (chooser.showSaveDialog(this)
                != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }

        try (
            java.io.PrintWriter out = new java.io.PrintWriter(
                chooser.getSelectedFile(),
                java.nio.charset.StandardCharsets.UTF_8
            )
        ) {
            for (int c = 0; c < tableModel.getColumnCount(); c++) {
                if (c > 0) out.print(";");

                out.print(tableModel.getColumnName(c));
            }

            out.println();

            for (int r = 0; r < tableModel.getRowCount(); r++) {
                if (!matchesCurrentSearch(r)) {
                    continue;
                }

                for (int c = 0; c < tableModel.getColumnCount(); c++) {
                    if (c > 0) out.print(";");

                    Object value = tableModel.getValueAt(r, c);

                    out.print(
                        value == null
                            ? ""
                            : value.toString().replace(";", " ")
                    );
                }

                out.println();
            }

            JOptionPane.showMessageDialog(
                this,
                "Laporan berhasil diekspor ke CSV.\n"
                + "Jumlah data: " + matchingRows
            );

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                this,
                ex.getMessage(),
                "Ekspor gagal",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }
    // =========================================================
    // EKSPOR JADWAL PER KELAS
    // =========================================================

    private void exportJadwalCsv() {
        if (selectedJadwalClass == null || jadwalDetailModel == null) {
            JOptionPane.showMessageDialog(this, "Pilih kelas terlebih dahulu.");
            return;
        }

        if (jadwalDetailModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Tidak ada jadwal untuk diekspor.");
            return;
        }

        String namaFile = "Jadwal_Kelas_"
            + selectedJadwalClass.nama.replaceAll("[^a-zA-Z0-9_-]", "_")
            + ".csv";

        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
        chooser.setSelectedFile(new java.io.File(namaFile));

        if (chooser.showSaveDialog(this)
                != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }

        java.io.File output = chooser.getSelectedFile();
        if (!output.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".csv")) {
            output = new java.io.File(output.getAbsolutePath() + ".csv");
        }

        try (
            java.io.PrintWriter writer = new java.io.PrintWriter(
                output,
                java.nio.charset.StandardCharsets.UTF_8
            )
        ) {
            writer.write('\uFEFF');

            for (int c = 0; c < jadwalDetailModel.getColumnCount(); c++) {
                if (c > 0) writer.print(";");
                writer.print(csvEscape(
                    jadwalDetailModel.getColumnName(c)
                ));
            }
            writer.println();

            for (int r = 0; r < jadwalDetailModel.getRowCount(); r++) {
                for (int c = 0; c < jadwalDetailModel.getColumnCount(); c++) {
                    if (c > 0) writer.print(";");

                    Object value = jadwalDetailModel.getValueAt(r, c);
                    writer.print(csvEscape(
                        value == null ? "" : value.toString()
                    ));
                }
                writer.println();
            }

            JOptionPane.showMessageDialog(
                this,
                "Jadwal berhasil diekspor:\n" + output.getAbsolutePath(),
                "Ekspor CSV Berhasil",
                JOptionPane.INFORMATION_MESSAGE
            );

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                this,
                "Gagal mengekspor CSV: " + ex.getMessage(),
                "Ekspor CSV",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // =========================================================
    // PDF JADWAL PER KELAS
    // =========================================================

    private void cetakJadwalPdf() {
        if (selectedJadwalClass == null || jadwalDetailModel == null) {
            JOptionPane.showMessageDialog(this, "Pilih kelas terlebih dahulu.");
            return;
        }

        if (jadwalDetailModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Tidak ada jadwal untuk dicetak.");
            return;
        }

        String namaKelas = selectedJadwalClass.nama;
        String namaFile = "Jadwal_Kelas_"
            + namaKelas.replaceAll("[^a-zA-Z0-9_-]", "_")
            + ".pdf";

        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
        chooser.setSelectedFile(new java.io.File(namaFile));

        if (chooser.showSaveDialog(this)
                != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }

        java.io.File output = chooser.getSelectedFile();
        if (!output.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
            output = new java.io.File(output.getAbsolutePath() + ".pdf");
        }

        try {
            Map<String, List<Object[]>> grouped =
                new LinkedHashMap<>();

            for (int r = 0; r < jadwalDetailModel.getRowCount(); r++) {
                String hari = String.valueOf(
                    jadwalDetailModel.getValueAt(r, 0)
                );

                Object[] row = new Object[]{
                    jadwalDetailModel.getValueAt(r, 1),
                    jadwalDetailModel.getValueAt(r, 2),
                    jadwalDetailModel.getValueAt(r, 3),
                    jadwalDetailModel.getValueAt(r, 4)
                };

                grouped.computeIfAbsent(
                    hari,
                    key -> new ArrayList<>()
                ).add(row);
            }

            Map<String, Map<String, List<Object[]>>> allData =
                new LinkedHashMap<>();

            allData.put(namaKelas, grouped);

            writeJadwalPdf(
                output,
                "JADWAL PELAJARAN",
                allData
            );

            JOptionPane.showMessageDialog(
                this,
                "PDF jadwal berhasil dibuat:\n" + output.getAbsolutePath(),
                "PDF Berhasil",
                JOptionPane.INFORMATION_MESSAGE
            );

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                this,
                "Gagal membuat PDF: " + ex.getMessage(),
                "Ekspor PDF",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // =========================================================
    // PDF SELURUH KELAS
    // =========================================================

    private void exportAllJadwalPdf() {
        String namaFile = "Jadwal_Seluruh_Kelas.pdf";

        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
        chooser.setSelectedFile(new java.io.File(namaFile));

        if (chooser.showSaveDialog(this)
                != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }

        java.io.File output = chooser.getSelectedFile();
        if (!output.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
            output = new java.io.File(output.getAbsolutePath() + ".pdf");
        }

        setCursor(java.awt.Cursor.getPredefinedCursor(
            java.awt.Cursor.WAIT_CURSOR
        ));

        final java.io.File outputFinal = output;

        ApiWorker.execute(
            () -> {
                JsonElement response =
                    SiejaApi.getInstance().laporan.jadwalKelas(null);

                if (response == null || !response.isJsonArray()) {
                    throw new IllegalStateException(
                        "Respons API jadwal seluruh kelas tidak valid."
                    );
                }

                JsonArray rows = response.getAsJsonArray();

                Map<String, Map<String, List<Object[]>>> allData =
                    new LinkedHashMap<>();

                for (JsonElement item : rows) {
                    if (item == null || !item.isJsonObject()) continue;

                    JsonObject obj = item.getAsJsonObject();

                    String kelas = getJadwalJsonString(obj, "nama_kelas");
                    String hari = getJadwalJsonString(obj, "nama_hari");

                    if (kelas.equals("-")) kelas = "Kelas Tidak Diketahui";
                    if (hari.equals("-")) hari = "Hari Tidak Diketahui";

                    Object[] row = new Object[]{
                        getJadwalJsonString(obj, "waktu_mulai"),
                        getJadwalJsonString(obj, "waktu_selesai"),
                        getJadwalJsonString(obj, "nama_mapel"),
                        getJadwalJsonString(obj, "nama_guru")
                    };

                    allData
                        .computeIfAbsent(kelas, key -> new LinkedHashMap<>())
                        .computeIfAbsent(hari, key -> new ArrayList<>())
                        .add(row);
                }

                if (allData.isEmpty()) {
                    throw new IllegalStateException(
                        "Belum ada data jadwal untuk seluruh kelas."
                    );
                }

                writeJadwalPdf(
                    outputFinal,
                    "JADWAL PELAJARAN SELURUH KELAS",
                    allData
                );

                return outputFinal.getAbsolutePath();
            },
            path -> {
                setCursor(java.awt.Cursor.getDefaultCursor());

                JOptionPane.showMessageDialog(
                    this,
                    "PDF seluruh kelas berhasil dibuat:\n" + path,
                    "Ekspor PDF Berhasil",
                    JOptionPane.INFORMATION_MESSAGE
                );
            },
            error -> {
                setCursor(java.awt.Cursor.getDefaultCursor());

                JOptionPane.showMessageDialog(
                    this,
                    "Gagal membuat PDF seluruh kelas:\n"
                        + error.getMessage(),
                    "Ekspor PDF",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        );
    }

    // =========================================================
    // PEMBUAT PDF A4 PORTRAIT
    // =========================================================

    private void writeJadwalPdf(
        java.io.File output,
        String judul,
        Map<String, Map<String, List<Object[]>>> allData
    ) throws Exception {

        org.openpdf.text.Document document =
            new org.openpdf.text.Document(
                org.openpdf.text.PageSize.A4,
                36,
                36,
                42,
                36
            );

        try {
            org.openpdf.text.pdf.PdfWriter.getInstance(
                document,
                new java.io.FileOutputStream(output)
            );

            document.addTitle(judul);
            document.addCreator("SIEJA - Sistem Informasi Akademik");
            document.open();

            org.openpdf.text.Font titleFont =
                new org.openpdf.text.Font(1, 16, 1, java.awt.Color.BLACK);

            org.openpdf.text.Font classFont =
                new org.openpdf.text.Font(1, 13, 1, java.awt.Color.BLACK);

            org.openpdf.text.Font dayFont =
                new org.openpdf.text.Font(1, 10, 1, java.awt.Color.BLACK);

            org.openpdf.text.Font headerFont =
                new org.openpdf.text.Font(1, 9, 1, java.awt.Color.WHITE);

            org.openpdf.text.Font bodyFont =
                new org.openpdf.text.Font(1, 9, 0, java.awt.Color.BLACK);

            org.openpdf.text.Paragraph heading =
                new org.openpdf.text.Paragraph(judul, titleFont);

            heading.setAlignment(org.openpdf.text.Element.ALIGN_CENTER);
            heading.setSpacingAfter(8);
            document.add(heading);

            org.openpdf.text.Paragraph date =
                new org.openpdf.text.Paragraph(
                    "Dicetak: "
                        + new java.text.SimpleDateFormat(
                            "dd MMMM yyyy HH:mm",
                            new java.util.Locale("id", "ID")
                        ).format(new java.util.Date()),
                    bodyFont
                );

            date.setAlignment(org.openpdf.text.Element.ALIGN_CENTER);
            date.setSpacingAfter(18);
            document.add(date);

            boolean firstClass = true;

            for (Map.Entry<String, Map<String, List<Object[]>>> classEntry
                    : allData.entrySet()) {

                if (!firstClass) {
                    document.newPage();
                }
                firstClass = false;

                org.openpdf.text.Paragraph classHeading =
                    new org.openpdf.text.Paragraph(
                        "KELAS " + classEntry.getKey(),
                        classFont
                    );

                classHeading.setSpacingAfter(12);
                document.add(classHeading);

                for (Map.Entry<String, List<Object[]>> dayEntry
                        : classEntry.getValue().entrySet()) {

                    org.openpdf.text.Paragraph dayHeading =
                        new org.openpdf.text.Paragraph(
                            dayEntry.getKey(),
                            dayFont
                        );

                    dayHeading.setSpacingBefore(7);
                    dayHeading.setSpacingAfter(5);
                    document.add(dayHeading);

                    org.openpdf.text.pdf.PdfPTable table =
                        new org.openpdf.text.pdf.PdfPTable(4);

                    table.setWidthPercentage(100);
                    table.setWidths(new float[]{2.2f, 2.2f, 4.0f, 4.0f});
                    table.setSpacingAfter(10);

                    addJadwalPdfCell(
                        table, "Jam Mulai", headerFont,
                        org.openpdf.text.Element.ALIGN_CENTER,
                        new java.awt.Color(35, 75, 135)
                    );

                    addJadwalPdfCell(
                        table, "Jam Selesai", headerFont,
                        org.openpdf.text.Element.ALIGN_CENTER,
                        new java.awt.Color(35, 75, 135)
                    );

                    addJadwalPdfCell(
                        table, "Mata Pelajaran", headerFont,
                        org.openpdf.text.Element.ALIGN_CENTER,
                        new java.awt.Color(35, 75, 135)
                    );

                    addJadwalPdfCell(
                        table, "Guru Pengampu", headerFont,
                        org.openpdf.text.Element.ALIGN_CENTER,
                        new java.awt.Color(35, 75, 135)
                    );

                    for (Object[] row : dayEntry.getValue()) {
                        for (Object value : row) {
                            addJadwalPdfCell(
                                table,
                                value == null ? "-" : value.toString(),
                                bodyFont,
                                org.openpdf.text.Element.ALIGN_LEFT,
                                java.awt.Color.WHITE
                            );
                        }
                    }

                    document.add(table);
                }
            }

        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    private void addJadwalPdfCell(
        org.openpdf.text.pdf.PdfPTable table,
        String value,
        org.openpdf.text.Font font,
        int alignment,
        java.awt.Color background
    ) {
        org.openpdf.text.pdf.PdfPCell cell =
            new org.openpdf.text.pdf.PdfPCell(
                new org.openpdf.text.Phrase(value, font)
            );

        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(
            org.openpdf.text.Element.ALIGN_CENTER
        );
        cell.setPadding(6);
        cell.setBackgroundColor(background);

        table.addCell(cell);
    }
    public JTable getTable() {
        return table;
    }

    public DefaultTableModel getTableModel() {
        return tableModel;
    }

    public void setStatus(String message) {
        status.setText(message);
    }
}












