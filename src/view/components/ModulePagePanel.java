package view.components;

import java.awt.BorderLayout;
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
    private boolean busy = false;
    private final boolean paginationEnabled;
    private final PagerBar pagerBar;
    private RowFilter<DefaultTableModel, Integer> searchFilter;
    private String selectedLevel = "";

    // Filter khusus Cetak Daftar Siswa
    private final JComboBox<String> kelasSiswaFilter = new JComboBox<>();
    private String selectedClassName = "";
    private boolean updatingClassSiswaFilter = false;

    // Filter khusus Cetak Jadwal per Kelas
    private final JComboBox<LookupOption> kelasJadwalFilter =
        new JComboBox<>();
    private boolean updatingClassJadwalFilter = false;
    private Long selectedJadwalClassId = null;
    private boolean jadwalClassOptionsLoaded = false;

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

        add(body, BorderLayout.CENTER);
        if (endpoint != null || reportEndpoint != null) {
            javax.swing.SwingUtilities.invokeLater(this::loadData);
        }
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

    private JPanel createToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        JPanel actions = new JPanel(
            new FlowLayout(FlowLayout.LEFT, 6, 0)
        );
        actions.setOpaque(false);

        if (reportMode) {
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

        if (isLaporanJadwal()) {
            kelasJadwalFilter.setFont(
                new Font("Segoe UI", Font.PLAIN, 12)
            );
            kelasJadwalFilter.setPreferredSize(
                new Dimension(155, 36)
            );
            kelasJadwalFilter.setFocusable(false);
            kelasJadwalFilter.setToolTipText(
                "Filter jadwal berdasarkan kelas"
            );

            kelasJadwalFilter.addActionListener(e -> {
                if (updatingClassJadwalFilter) return;

                LookupOption selected =
                    (LookupOption) kelasJadwalFilter.getSelectedItem();

                selectedJadwalClassId =
                    selected == null ? null : selected.id;

                currentPage = 1;
                loadData();
            });

            searchWrapper.add(kelasJadwalFilter);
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
            text.equals("Ekspor CSV") ? 92 : 76,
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
        busy = true;
        setStatus("Memuat data dari Application Tier...");
        ApiWorker.execute(() -> {
            if (reportEndpoint != null) {
                if (reportEndpoint.equals("jadwal")) return SiejaApi.getInstance().laporan.jadwalKelas(selectedJadwalClassId);
                if (reportEndpoint.equals("nilai")) return SiejaApi.getInstance().laporan.nilaiSiswa(null, null);
            }
            return SiejaApi.getInstance().client.get(endpoint);
        }, data -> {
            busy = false;
            records.clear();
            tableModel.setRowCount(0);
            if (data != null && data.isJsonArray()) {
                JsonArray arr = data.getAsJsonArray();
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    JsonObject obj = el.getAsJsonObject();
                    records.add(obj);
                    Object[] row = new Object[tableModel.getColumnCount()];
                    for (int i=0; i<row.length; i++) {
                        String key = i < fieldKeys.length ? fieldKeys[i] : null;
                        row[i] = key != null && obj.has(key) && !obj.get(key).isJsonNull()
                            ? obj.get(key).getAsString() : "";
                    }
                    tableModel.addRow(row);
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
                currentPage = 1;
                refreshPagination();
            }
            setStatus("Berhasil memuat " + records.size() + " data dari Application Tier.");
        }, error -> {
            busy = false;
            setStatus("Gagal memuat data: " + error.getMessage());
            JOptionPane.showMessageDialog(this, error.getMessage(), "Kesalahan API", JOptionPane.ERROR_MESSAGE);
        });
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

    private void refreshLaporanJadwalClassOptions() {
        if (!isLaporanJadwal()) return;

        Long oldClassId = selectedJadwalClassId;
        updatingClassJadwalFilter = true;

        setStatus("Memuat pilihan kelas jadwal...");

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
                List<LookupOption> daftarKelas = new ArrayList<>();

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

                    if (id > 0 && !nama.isEmpty()) {
                        daftarKelas.add(new LookupOption(id, nama));
                    }
                }

                daftarKelas.sort(
                    (a, b) -> String.CASE_INSENSITIVE_ORDER.compare(
                        a.nama, b.nama
                    )
                );

                kelasJadwalFilter.removeAllItems();
                kelasJadwalFilter.addItem(
                    new LookupOption(null, "Semua Kelas")
                );

                LookupOption pilihanLama = null;

                for (LookupOption option : daftarKelas) {
                    kelasJadwalFilter.addItem(option);

                    if (oldClassId != null
                            && oldClassId.equals(option.id)) {
                        pilihanLama = option;
                    }
                }

                if (pilihanLama != null) {
                    kelasJadwalFilter.setSelectedItem(pilihanLama);
                    selectedJadwalClassId = pilihanLama.id;
                } else {
                    kelasJadwalFilter.setSelectedIndex(0);
                    selectedJadwalClassId = null;
                }

                updatingClassJadwalFilter = false;
                jadwalClassOptionsLoaded = true;

                setStatus(
                    "Berhasil memuat " + daftarKelas.size()
                    + " pilihan kelas jadwal."
                );
            },
            error -> {
                updatingClassJadwalFilter = false;

                setStatus(
                    "Gagal memuat pilihan kelas jadwal: "
                    + error.getMessage()
                );
            }
        );
    }

    private void showForm(boolean edit) {
        if (endpoint == null || editKeys.length == 0) return;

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
        int selected = table.getSelectedRow();
        if (edit && selected < 0) {
            JOptionPane.showMessageDialog(this,
                "Pilih data yang ingin diubah terlebih dahulu.");
            return;
        }

        JsonObject current = edit
            ? records.get(table.convertRowIndexToModel(selected))
            : new JsonObject();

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
            } else if (isNilaiForm()
                    && ("id_siswa".equals(key) || "id_mapel".equals(key))) {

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

            if (isNilaiForm()
                    && ("id_siswa".equals(key) || "id_mapel".equals(key))) {
                @SuppressWarnings("unchecked")
                JComboBox<LookupOption> combo =
                    (JComboBox<LookupOption>) inputs[i];

                LookupOption option =
                    (LookupOption) combo.getSelectedItem();

                if (option == null || option.id == null) {
                    JOptionPane.showMessageDialog(this,
                        "Pilih " + labelFor(key) + " terlebih dahulu.");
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
                loadData();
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
    private void deleteSelected() {
        if (endpoint == null) return;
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

    private String labelFor(String key) {
        if ("id_siswa".equals(key)) return "Nama Siswa";
        if ("id_mapel".equals(key)) return "Mata Pelajaran";

        return key.replace("id_", "ID ").replace('_', ' ').toUpperCase();
    }

    private void exportCsv() {
        if (tableModel.getRowCount() == 0) { JOptionPane.showMessageDialog(this, "Tidak ada data untuk diekspor."); return; }
        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
        chooser.setSelectedFile(new java.io.File("laporan-" + title.toLowerCase().replace(' ', '-') + ".csv"));
        if (chooser.showSaveDialog(this) != javax.swing.JFileChooser.APPROVE_OPTION) return;
        try (java.io.PrintWriter out = new java.io.PrintWriter(chooser.getSelectedFile(), java.nio.charset.StandardCharsets.UTF_8)) {
            for (int c=0;c<tableModel.getColumnCount();c++) { if(c>0)out.print(";"); out.print(tableModel.getColumnName(c)); }
            out.println();
            for (int r=0;r<tableModel.getRowCount();r++) {
                for(int c=0;c<tableModel.getColumnCount();c++) { if(c>0)out.print(";"); out.print(String.valueOf(tableModel.getValueAt(r,c)).replace(";"," ")); }
                out.println();
            }
            JOptionPane.showMessageDialog(this, "Laporan berhasil diekspor ke CSV.");
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Ekspor gagal", JOptionPane.ERROR_MESSAGE); }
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