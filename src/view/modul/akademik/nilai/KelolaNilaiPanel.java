package view.modul.akademik.nilai;

import api.SiejaApi;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import controller.NilaiSiswaController;
import api.RealtimeClient;
import worker.ApiWorker;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.regex.Pattern;
import view.component.PagerBar;

public class KelolaNilaiPanel extends JPanel {

    private static final Color PRIMARY = new Color(35, 75, 135);
    private static final Color TEXT = new Color(42, 52, 68);
    private static final Color MUTED = new Color(125, 137, 154);
    private static final Color BORDER = new Color(215, 221, 228);
    private static final Color ALT = new Color(240, 245, 252);
    private static final Color SELECTED = new Color(229, 239, 255);

    private final NilaiSiswaController controller;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardPanel = new JPanel(cardLayout);

    private final DefaultTableModel siswaModel;
    private final JTable siswaTable;

    private final DefaultTableModel nilaiModel;
    private final JTable nilaiTable;

    private final List<JsonObject> siswaRecords = new ArrayList<>();
    private final List<JsonObject> nilaiRecords = new ArrayList<>();
    private final List<JsonObject> jadwalRecords = new ArrayList<>();
    private final List<JsonObject> ampuRecords = new ArrayList<>();
    private final List<JsonObject> detailSubjects = new ArrayList<>();

    private static final int PAGE_SIZE = 50;
    private final PagerBar pager = new PagerBar();
    private final JLabel countLabel = new JLabel();
    private final Map<String, Long> classIds = new LinkedHashMap<>();
    private int page = 1;
    private int totalPages = 1;
    private int totalData = 0;
    private String searchText = "";
    private boolean reloadPending = false;
    private boolean realtimeRefreshPending = false;
    private final Timer realtimeTimer = new Timer(300, e -> refreshFromRealtime());
    private final RealtimeClient.ChangeListener realtimeListener = this::onRealtimeChange;
    private boolean realtimeRegistered;
    private final Timer searchTimer = new Timer(350, e -> {
        page = 1;
        loadData();
    });

    private JComboBox<String> kelasFilter;
    private JTextField searchField;
    private JLabel statusLabel;
    private JLabel namaLabel;
    private JLabel kelasLabel;
    private JLabel rataLabel;
    private JLabel jumlahMapelLabel;

    private JsonObject selectedSiswa;
    private boolean busy;
    private boolean updatingFilter;

    public KelolaNilaiPanel() {
        controller = new NilaiSiswaController(SiejaApi.getInstance().nilaiSiswa);

        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(24, 24, 18, 24));

        siswaModel = new DefaultTableModel(new String[]{"Nama Siswa", "Kelas"}, 0) {
            @Override public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        siswaTable = new JTable(siswaModel);
        searchTimer.setRepeats(false);

        nilaiModel = new DefaultTableModel(
            new String[]{"Mata Pelajaran", "Tugas", "UTS", "UAS", "Nilai Akhir"}, 0
        ) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        nilaiTable = new JTable(nilaiModel);

        cardPanel.add(createStudentPage(), "STUDENTS");
        cardPanel.add(createDetailPage(), "DETAIL");

        add(createHeading(), BorderLayout.NORTH);
        add(cardPanel, BorderLayout.CENTER);

        statusLabel = new JLabel("Memuat data...");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        statusLabel.setForeground(MUTED);
        statusLabel.setBorder(new EmptyBorder(10, 1, 0, 0));
        add(statusLabel, BorderLayout.SOUTH);

        pager.setOnPageChange(nextPage -> {
            page = nextPage;
            loadData();
        });

        realtimeTimer.setRepeats(false);
        loadData();
    }

    private void onRealtimeChange(String resource, String action) {
        if (!isRelevantRealtimeResource(resource)) return;
        // RealtimeClient memanggil listener di Swing EDT.
        realtimeTimer.restart();
    }

    private boolean isRelevantRealtimeResource(String resource) {
        if (resource == null || resource.isBlank()) return false;
        String key = resource.toLowerCase(java.util.Locale.ROOT)
            .replace("-", "").replace("_", "").replace(".", "").replace(" ", "");
        if ("*".equals(resource)) return true;

        // Perubahan nilai dan data pembentuk rapor.
        if (key.contains("nilai") || key.contains("jadwal")
                || key.contains("ampu") || key.contains("mapel")) return true;

        // Perubahan data siswa/kelas memengaruhi daftar dan identitas rapor.
        return key.contains("siswa") || key.contains("kelas");
    }

    private void refreshFromRealtime() {
        if (!isDisplayable()) return;
        if (busy) {
            realtimeRefreshPending = true;
            return;
        }
        realtimeRefreshPending = false;
        if (cardPanel.isAncestorOf(nilaiTable) && selectedSiswa != null
                && isDetailVisible()) {
            reloadDetail();
        } else {
            page = Math.min(page, totalPages);
            loadData();
        }
    }

    private boolean isDetailVisible() {
        return nilaiTable.isShowing();
    }

    private void processPendingRealtimeRefresh() {
        if (!realtimeRefreshPending) return;
        realtimeRefreshPending = false;
        realtimeTimer.restart();
    }

    private JPanel createHeading() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(0, 0, 18, 0));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Color.WHITE);

        JLabel title = new JLabel("Kelola Nilai Siswa");
        title.setFont(new Font("Segoe UI", Font.BOLD, 25));
        title.setForeground(TEXT);

        JLabel subtitle = new JLabel("Mengelola nilai siswa berdasarkan kelas dan mata pelajaran.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(MUTED);

        content.add(title);
        content.add(Box.createVerticalStrut(7));
        content.add(subtitle);

        JPanel line = new JPanel();
        line.setBackground(BORDER);
        line.setPreferredSize(new Dimension(0, 1));

        panel.add(content, BorderLayout.CENTER);
        panel.add(line, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createStudentPage() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Color.WHITE);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(Color.WHITE);

        JButton reload = button("Muat Ulang", Color.WHITE, PRIMARY);
        reload.addActionListener(e -> loadData());

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setBackground(Color.WHITE);

        kelasFilter = new JComboBox<>();
        kelasFilter.addItem("Semua Kelas");
        kelasFilter.setPreferredSize(new Dimension(145, 35));
        kelasFilter.addActionListener(e -> {
            if (!updatingFilter) {
                page = 1;
                loadData();
            }
        });

        searchField = new JTextField(16);
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        searchField.setForeground(TEXT);
        searchField.setCaretColor(PRIMARY);
        searchField.setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
        searchField.setToolTipText("Cari nama siswa...");

        JPanel searchBox = new JPanel(new BorderLayout(6, 0));
        searchBox.setBackground(Color.WHITE);
        searchBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            new EmptyBorder(0, 9, 0, 9)
        ));
        searchBox.setPreferredSize(new Dimension(235, 36));

        JLabel searchIcon = new JLabel("⌕");
        searchIcon.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 21));
        searchIcon.setForeground(MUTED);
        searchBox.add(searchIcon, BorderLayout.WEST);
        searchBox.add(searchField, BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            private void changed() {
                searchText = searchField.getText().trim();
                searchTimer.restart();
            }
            @Override public void insertUpdate(DocumentEvent e) { changed(); }
            @Override public void removeUpdate(DocumentEvent e) { changed(); }
            @Override public void changedUpdate(DocumentEvent e) { changed(); }
        });

        filters.add(kelasFilter);
        filters.add(searchBox);
        toolbar.add(reload, BorderLayout.WEST);
        toolbar.add(filters, BorderLayout.EAST);

        configureTable(siswaTable);
        siswaTable.setRowHeight(43);
        siswaTable.setAutoCreateRowSorter(false);
        siswaTable.getColumnModel().getColumn(0).setPreferredWidth(400);
        siswaTable.getColumnModel().getColumn(1).setPreferredWidth(220);
        siswaTable.setToolTipText("Klik dua kali pada siswa untuk melihat detail nilai.");
        siswaTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int viewRow = siswaTable.rowAtPoint(e.getPoint());
                    if (viewRow >= 0) {
                        siswaTable.setRowSelectionInterval(viewRow, viewRow);
                        openSelectedStudent();
                    }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(siswaTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        scroll.getViewport().setBackground(Color.WHITE);

        JPanel footer = new JPanel(new BorderLayout(0, 6));
        footer.setBackground(Color.WHITE);
        countLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        countLabel.setForeground(MUTED);
        footer.add(pager, BorderLayout.NORTH);
        footer.add(countLabel, BorderLayout.SOUTH);

        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createDetailPage() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Color.WHITE);

        JButton back = button("Kembali", Color.WHITE, PRIMARY);
        back.addActionListener(e -> cardLayout.show(cardPanel, "STUDENTS"));

        JLabel title = new JLabel("RAPOR NILAI SISWA");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(PRIMARY);

        JPanel heading = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        heading.setBackground(Color.WHITE);
        heading.add(back);
        heading.add(title);

        JPanel summary = new JPanel(new GridLayout(1, 4, 12, 0));
        summary.setBackground(Color.WHITE);
        summary.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER), new EmptyBorder(10, 12, 10, 12)
        ));
        namaLabel = summaryLabel("NAMA SISWA", "-");
        kelasLabel = summaryLabel("KELAS", "-");
        rataLabel = summaryLabel("RATA-RATA", "0,00");
        jumlahMapelLabel = summaryLabel("JUMLAH MAPEL", "0");
        summary.add(namaLabel);
        summary.add(kelasLabel);
        summary.add(rataLabel);
        summary.add(jumlahMapelLabel);

        configureTable(nilaiTable);
        nilaiTable.setRowHeight(36);
        nilaiTable.setAutoCreateRowSorter(true);
        JScrollPane scroll = new JScrollPane(nilaiTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));

        JLabel tableTitle = new JLabel("Rincian Nilai Mata Pelajaran");
        tableTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tableTitle.setForeground(TEXT);

        JPanel tablePanel = new JPanel(new BorderLayout(0, 9));
        tablePanel.setBackground(Color.WHITE);
        tablePanel.add(tableTitle, BorderLayout.NORTH);
        tablePanel.add(scroll, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setBackground(Color.WHITE);

        JPanel summaryActions = new JPanel(new BorderLayout(0, 10));
        summaryActions.setBackground(Color.WHITE);
        summaryActions.add(summary, BorderLayout.NORTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setBackground(Color.WHITE);

        JButton add = button("Tambah Nilai", PRIMARY, Color.WHITE);
        JButton edit = button("Ubah Nilai", new Color(220, 235, 250), PRIMARY);
        JButton delete = button("Hapus Nilai", new Color(255, 238, 238), new Color(180, 55, 55));
        JButton reload = button("Muat Ulang", Color.WHITE, PRIMARY);

        add.addActionListener(e -> showGradeForm(false));
        edit.addActionListener(e -> showGradeForm(true));
        delete.addActionListener(e -> deleteGrade());
        reload.addActionListener(e -> reloadDetail());

        actions.add(add);
        actions.add(edit);
        actions.add(delete);
        actions.add(reload);

        summaryActions.add(actions, BorderLayout.SOUTH);
        center.add(summaryActions, BorderLayout.NORTH);
        center.add(tablePanel, BorderLayout.CENTER);

        panel.add(heading, BorderLayout.NORTH);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    private JLabel summaryLabel(String title, String value) {
        JLabel label = new JLabel("<html><span style='color:#7D899A;font-size:10px'>"
            + title + "</span> <b>" + value + "</b></html>");
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        return label;
    }

    private JButton button(String text, Color background, Color foreground) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setForeground(foreground);
        button.setBackground(background);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER), new EmptyBorder(8, 14, 8, 14)
        ));
        return button;
    }

    private void configureTable(JTable table) {
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXT);
        table.setBackground(Color.WHITE);
        table.setRowHeight(41);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(SELECTED);
        table.setSelectionForeground(PRIMARY);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        table.getTableHeader().setBackground(PRIMARY);
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setPreferredSize(new Dimension(0, 46));
        table.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer header = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(
                JTable t, Object value, boolean selected, boolean focus, int row, int column
            ) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                    t, value, selected, focus, row, column
                );
                label.setFont(new Font("Segoe UI", Font.BOLD, 13));
                label.setForeground(Color.WHITE);
                label.setBackground(PRIMARY);
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setBorder(new EmptyBorder(0, 5, 0, 5));
                return label;
            }
        };
        table.getTableHeader().setDefaultRenderer(header);

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(
                JTable t, Object value, boolean selected, boolean focus, int row, int column
            ) {
                super.getTableCellRendererComponent(t, value, selected, focus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                setBorder(new EmptyBorder(0, 5, 0, 5));
                if (selected) {
                    setBackground(SELECTED);
                    setForeground(PRIMARY);
                } else {
                    setBackground(row % 2 == 0 ? Color.WHITE : ALT);
                    setForeground(TEXT);
                }
                return this;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
    }

    private void loadData() {
        if (busy) {
            reloadPending = true;
            return;
        }

        busy = true;
        reloadPending = false;
        pager.setBusy(true);
        siswaTable.setEnabled(false);
        statusLabel.setText("Memuat halaman siswa, nilai, jadwal, dan mata pelajaran...");

        final int requestedPage = page;
        final String keyword = searchText;
        final String selectedClass = (String) kelasFilter.getSelectedItem();

        ApiWorker.execute(() -> {
            Map<String, Object> filters = new HashMap<>();
            Long classId = selectedClass == null || selectedClass.equals("Semua Kelas")
                ? null : classIds.get(selectedClass);
            if (classId != null) filters.put("id_kelas", classId);

            JsonElement siswaPage = SiejaApi.getInstance().siswa.getPage(
                requestedPage, PAGE_SIZE, keyword, filters
            );
            JsonElement nilai = SiejaApi.getInstance().nilaiSiswa.getAll();
            JsonElement jadwal = SiejaApi.getInstance().jadwal.getAll();
            JsonElement ampu = SiejaApi.getInstance().ampuMapel.getAll();
            JsonElement kelas = SiejaApi.getInstance().kelas.getAll();

            if (siswaPage == null || !siswaPage.isJsonObject()) {
                throw new IllegalStateException("Respons halaman siswa tidak valid.");
            }
            requireArray(nilai, "nilai siswa");
            requireArray(jadwal, "jadwal");
            requireArray(ampu, "ampu mata pelajaran");
            requireArray(kelas, "kelas");

            return new DataBundle(
                siswaPage.getAsJsonObject(), nilai.getAsJsonArray(),
                jadwal.getAsJsonArray(), ampu.getAsJsonArray(), kelas.getAsJsonArray()
            );
        }, data -> {
            siswaRecords.clear();
            nilaiRecords.clear();
            jadwalRecords.clear();
            ampuRecords.clear();
            siswaModel.setRowCount(0);

            JsonObject pageResult = data.siswaPage;
            totalData = pageResult.has("total") && !pageResult.get("total").isJsonNull()
                ? pageResult.get("total").getAsInt() : 0;
            totalPages = Math.max(1,
                pageResult.has("total_pages") && !pageResult.get("total_pages").isJsonNull()
                    ? pageResult.get("total_pages").getAsInt() : 1
            );

            if (requestedPage > totalPages) {
                page = totalPages;
                reloadPending = true;
                return;
            }

            JsonArray items = pageResult.has("items") && pageResult.get("items").isJsonArray()
                ? pageResult.getAsJsonArray("items") : new JsonArray();
            addObjects(siswaRecords, items);
            addObjects(nilaiRecords, data.nilai);
            addObjects(jadwalRecords, data.jadwal);
            addObjects(ampuRecords, data.ampu);

            for (JsonObject siswa : siswaRecords) {
                siswaModel.addRow(new Object[]{
                    getString(siswa, "nama"), getString(siswa, "nama_kelas")
                });
            }

            updateClassFilter(data.kelas);
            updatePagerCount();
            statusLabel.setText("Berhasil memuat " + siswaRecords.size()
                + " siswa pada halaman " + page + ".");
        }, error -> {
            statusLabel.setText("Gagal memuat data: " + error.getMessage());
            JOptionPane.showMessageDialog(this, error.getMessage(),
                "Kesalahan API", JOptionPane.ERROR_MESSAGE);
        }, () -> {
            busy = false;
            pager.setBusy(false);
            siswaTable.setEnabled(true);
            if (reloadPending) {
                reloadPending = false;
                loadData();
            } else {
                processPendingRealtimeRefresh();
            }
        });
    }

    private void updatePagerCount() {
        pager.update(page, totalPages);
        int start = totalData == 0 ? 0 : ((page - 1) * PAGE_SIZE) + 1;
        int end = Math.min(start + siswaRecords.size() - 1, totalData);
        String range = totalData == 0 ? "0" : formatNumber(start) + "-" + formatNumber(end);
        String suffix = searchText.isEmpty() ? "" : " (hasil pencarian)";
        String selectedClass = (String) kelasFilter.getSelectedItem();
        if (selectedClass != null && !selectedClass.equals("Semua Kelas")) {
            suffix += " (filter kelas aktif)";
        }
        countLabel.setText("Menampilkan " + range + " dari "
            + formatNumber(totalData) + " data siswa" + suffix);
    }

    private String formatNumber(int value) {
        return String.format("%,d", value).replace(',', '.');
    }

    private void reloadDetail() {
        if (busy || selectedSiswa == null) return;
        busy = true;
        statusLabel.setText("Memuat ulang rapor siswa...");

        ApiWorker.execute(() -> {
            JsonElement nilai = SiejaApi.getInstance().nilaiSiswa.getAll();
            JsonElement jadwal = SiejaApi.getInstance().jadwal.getAll();
            JsonElement ampu = SiejaApi.getInstance().ampuMapel.getAll();
            requireArray(nilai, "nilai siswa");
            requireArray(jadwal, "jadwal");
            requireArray(ampu, "ampu mata pelajaran");
            return new JsonArray[]{nilai.getAsJsonArray(), jadwal.getAsJsonArray(), ampu.getAsJsonArray()};
        }, data -> {
            busy = false;
            nilaiRecords.clear();
            jadwalRecords.clear();
            ampuRecords.clear();
            addObjects(nilaiRecords, data[0]);
            addObjects(jadwalRecords, data[1]);
            addObjects(ampuRecords, data[2]);
            showStudentDetail();
            statusLabel.setText("Rapor siswa berhasil diperbarui.");
            processPendingRealtimeRefresh();
        }, error -> {
            busy = false;
            statusLabel.setText("Gagal memuat ulang rapor siswa.");
            processPendingRealtimeRefresh();
            JOptionPane.showMessageDialog(this, error.getMessage(),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
        });
    }

    private void requireArray(JsonElement element, String name) {
        if (element == null || !element.isJsonArray()) {
            throw new IllegalStateException("Respons data " + name + " bukan array JSON.");
        }
    }

    private void addObjects(List<JsonObject> target, JsonArray array) {
        for (JsonElement item : array) {
            if (item != null && item.isJsonObject()) target.add(item.getAsJsonObject());
        }
    }

    private void updateClassFilter(JsonArray classes) {
        String previous = (String) kelasFilter.getSelectedItem();
        updatingFilter = true;
        classIds.clear();
        kelasFilter.removeAllItems();
        kelasFilter.addItem("Semua Kelas");

        for (JsonElement item : classes) {
            if (!item.isJsonObject()) continue;
            JsonObject kelas = item.getAsJsonObject();
            Long id = getLong(kelas, "id_kelas");
            String name = getString(kelas, "nama");
            if (id != null && !name.isBlank()) {
                classIds.put(name, id);
                kelasFilter.addItem(name);
            }
        }

        if (previous != null) kelasFilter.setSelectedItem(previous);
        if (kelasFilter.getSelectedIndex() < 0) kelasFilter.setSelectedIndex(0);
        updatingFilter = false;
    }

    private void openSelectedStudent() {
        int selected = siswaTable.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Pilih siswa terlebih dahulu.",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = siswaTable.convertRowIndexToModel(selected);
        if (modelRow < 0 || modelRow >= siswaRecords.size()) return;
        selectedSiswa = siswaRecords.get(modelRow);
        showStudentDetail();
    }

    private void showStudentDetail() {
        if (selectedSiswa == null) return;
        long idSiswa = getLong(selectedSiswa, "id_siswa");
        long idKelas = getLong(selectedSiswa, "id_kelas");

        namaLabel.setText(summaryHtml("NAMA SISWA", getString(selectedSiswa, "nama")));
        kelasLabel.setText(summaryHtml("KELAS", getString(selectedSiswa, "nama_kelas")));

        detailSubjects.clear();
        nilaiModel.setRowCount(0);

        Map<Long, JsonObject> ampuById = new LinkedHashMap<>();
        for (JsonObject ampu : ampuRecords) {
            long idAmpu = getLong(ampu, "id_ampu");
            if (idAmpu >= 0) ampuById.put(idAmpu, ampu);
        }

        Map<Long, JsonObject> subjects = new LinkedHashMap<>();
        for (JsonObject jadwal : jadwalRecords) {
            if (getLong(jadwal, "id_kelas") != idKelas) continue;
            long idAmpu = getLong(jadwal, "id_ampu");
            JsonObject ampu = ampuById.get(idAmpu);
            if (ampu == null) continue;
            long idMapel = getLong(ampu, "id_mapel");
            if (idMapel < 0) continue;
            subjects.putIfAbsent(idMapel, ampu);
        }

        Map<Long, JsonObject> grades = new LinkedHashMap<>();
        for (JsonObject nilai : nilaiRecords) {
            if (getLong(nilai, "id_siswa") != idSiswa) continue;
            long idMapel = getLong(nilai, "id_mapel");
            if (idMapel >= 0) grades.put(idMapel, nilai);
        }

        double total = 0;
        int counted = 0;
        for (Map.Entry<Long, JsonObject> entry : subjects.entrySet()) {
            long idMapel = entry.getKey();
            JsonObject ampu = entry.getValue();
            JsonObject nilai = grades.get(idMapel);

            JsonObject subject = new JsonObject();
            subject.addProperty("id_mapel", idMapel);
            subject.addProperty("nama_mapel", getString(ampu, "nama_mapel"));
            if (nilai != null) subject.add("nilai", nilai);
            detailSubjects.add(subject);

            String tugas = nilai == null ? "—" : displayValue(nilai, "nilai_tugas");
            String uts = nilai == null ? "—" : displayValue(nilai, "nilai_uts");
            String uas = nilai == null ? "—" : displayValue(nilai, "nilai_uas");
            String akhir = nilai == null ? "—" : displayValue(nilai, "nilai_akhir");

            nilaiModel.addRow(new Object[]{getString(ampu, "nama_mapel"), tugas, uts, uas, akhir});

            if (nilai != null && hasValue(nilai, "nilai_akhir")) {
                total += nilai.get("nilai_akhir").getAsDouble();
                counted++;
            }
        }

        double average = counted == 0 ? 0 : total / counted;
        rataLabel.setText(summaryHtml("RATA-RATA", String.format(java.util.Locale.US, "%.2f", average)));
        jumlahMapelLabel.setText(summaryHtml("JUMLAH MAPEL", String.valueOf(detailSubjects.size())));

        if (detailSubjects.isEmpty()) {
            statusLabel.setText("Belum ditemukan mata pelajaran dari jadwal kelas siswa ini.");
        } else {
            statusLabel.setText("Menampilkan " + detailSubjects.size()
                + " mata pelajaran berdasarkan jadwal kelas.");
        }
        cardLayout.show(cardPanel, "DETAIL");
    }

    private String summaryHtml(String title, String value) {
        return "<html><span style='color:#7D899A;font-size:10px'>" + title
            + "</span> <b>" + escapeHtml(value) + "</b></html>";
    }

    private void showGradeForm(boolean edit) {
        if (busy || selectedSiswa == null) return;
        int selected = nilaiTable.getSelectedRow();
        JsonObject currentSubject = null;
        if (edit) {
            if (selected < 0) {
                JOptionPane.showMessageDialog(this, "Pilih mata pelajaran yang ingin diubah.",
                    "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int modelRow = nilaiTable.convertRowIndexToModel(selected);
            currentSubject = detailSubjects.get(modelRow);
            if (!currentSubject.has("nilai")) {
                JOptionPane.showMessageDialog(this,
                    "Nilai mata pelajaran ini belum diinput. Gunakan Tambah Nilai.",
                    "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        JComboBox<SubjectOption> mapelCombo = new JComboBox<>();
        for (JsonObject subject : detailSubjects) {
            if (edit) {
                if (getLong(subject, "id_mapel") != getLong(currentSubject, "id_mapel")) {
                    continue;
                }
            } else if (subject.has("nilai")) {
                continue;
            }

            mapelCombo.addItem(new SubjectOption(
                getLong(subject, "id_mapel"), getString(subject, "nama_mapel")
            ));
        }

        JTextField tugas = new JTextField(12);
        JTextField uts = new JTextField(12);
        JTextField uas = new JTextField(12);

        if (edit) {
            JsonObject nilai = currentSubject.getAsJsonObject("nilai");
            mapelCombo.setEnabled(false);
            tugas.setText(formValue(nilai, "nilai_tugas"));
            uts.setText(formValue(nilai, "nilai_uts"));
            uas.setText(formValue(nilai, "nilai_uas"));
        }

        if (mapelCombo.getItemCount() == 0) {
            JOptionPane.showMessageDialog(this,
                "Tidak ada mata pelajaran yang bisa ditambahkan. Semua mapel mungkin sudah memiliki nilai.",
                "Informasi", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JPanel form = new JPanel(new GridLayout(4, 2, 10, 12));
        form.setPreferredSize(new Dimension(390, 155));
        form.add(new JLabel("MATA PELAJARAN"));
        form.add(mapelCombo);
        form.add(new JLabel("NILAI TUGAS"));
        form.add(tugas);
        form.add(new JLabel("NILAI UTS"));
        form.add(uts);
        form.add(new JLabel("NILAI UAS"));
        form.add(uas);

        int result = JOptionPane.showConfirmDialog(this, form,
            edit ? "Ubah Nilai Siswa" : "Tambah Nilai Siswa",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        SubjectOption subject = (SubjectOption) mapelCombo.getSelectedItem();
        if (subject == null) return;

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id_siswa", getLong(selectedSiswa, "id_siswa"));
        payload.put("id_mapel", subject.id);
        try {
            payload.put("nilai_tugas", parseScore(tugas.getText(), "Tugas"));
            payload.put("nilai_uts", parseScore(uts.getText(), "UTS"));
            payload.put("nilai_uas", parseScore(uas.getText(), "UAS"));
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Validasi Nilai", JOptionPane.WARNING_MESSAGE);
            return;
        }
        saveGrade(edit, currentSubject, payload);
    }

    private Double parseScore(String value, String field) {
        String input = value.trim();
        if (input.isEmpty()) return null;
        double score;
        try {
            score = Double.parseDouble(input.replace(',', '.'));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Nilai " + field + " harus berupa angka.");
        }
        if (score < 0 || score > 100) {
            throw new IllegalArgumentException("Nilai " + field + " harus antara 0 sampai 100.");
        }
        return score;
    }

    private void saveGrade(boolean edit, JsonObject current, Map<String, Object> payload) {
        busy = true;
        statusLabel.setText("Menyimpan nilai siswa...");
        ApiWorker.execute(() -> {
            if (edit) {
                JsonObject nilai = current.getAsJsonObject("nilai");
                long id = getLong(nilai, "id_nilai");
                if (id < 0) throw new IllegalStateException("ID nilai tidak ditemukan.");
                return controller.update(id, payload);
            }
            return controller.create(payload);
        }, result -> {
            busy = false;
            JOptionPane.showMessageDialog(this, "Data nilai berhasil disimpan.",
                "Informasi", JOptionPane.INFORMATION_MESSAGE);
            realtimeRefreshPending = false;
            reloadDetail();
        }, error -> {
            busy = false;
            statusLabel.setText("Gagal menyimpan nilai.");
            processPendingRealtimeRefresh();
            JOptionPane.showMessageDialog(this, error.getMessage(),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
        });
    }

    private void deleteGrade() {
        if (busy) return;
        int selected = nilaiTable.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Pilih mata pelajaran terlebih dahulu.",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = nilaiTable.convertRowIndexToModel(selected);
        JsonObject subject = detailSubjects.get(modelRow);
        if (!subject.has("nilai")) {
            JOptionPane.showMessageDialog(this, "Mata pelajaran ini belum memiliki nilai.",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JsonObject nilai = subject.getAsJsonObject("nilai");
        long id = getLong(nilai, "id_nilai");
        if (id < 0) return;

        int confirm = JOptionPane.showConfirmDialog(this,
            "Hapus nilai mata pelajaran " + getString(subject, "nama_mapel") + "?",
            "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        busy = true;
        statusLabel.setText("Menghapus nilai siswa...");
        ApiWorker.execute(() -> controller.delete(id), result -> {
            busy = false;
            JOptionPane.showMessageDialog(this, "Nilai berhasil dihapus.",
                "Informasi", JOptionPane.INFORMATION_MESSAGE);
            realtimeRefreshPending = false;
            reloadDetail();
        }, error -> {
            busy = false;
            processPendingRealtimeRefresh();
            JOptionPane.showMessageDialog(this, error.getMessage(),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
        });
    }

    private String displayValue(JsonObject object, String key) {
        if (!hasValue(object, key)) return "—";
        return object.get(key).getAsString();
    }

    private String formValue(JsonObject object, String key) {
        if (!hasValue(object, key)) return "";
        return object.get(key).getAsString();
    }

    private boolean hasValue(JsonObject object, String key) {
        return object != null && object.has(key) && !object.get(key).isJsonNull();
    }

    private String getString(JsonObject object, String key) {
        if (!hasValue(object, key)) return "";
        return object.get(key).getAsString();
    }

    private long getLong(JsonObject object, String key) {
        if (!hasValue(object, key)) return -1;
        try { return object.get(key).getAsLong(); }
        catch (Exception ex) { return -1; }
    }

    private String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (!realtimeRegistered) {
            RealtimeClient realtime = RealtimeClient.getInstance();
            realtime.addListener(realtimeListener);
            realtime.start();
            realtimeRegistered = true;
        }
    }

    @Override
    public void removeNotify() {
        realtimeTimer.stop();
        if (realtimeRegistered) {
            RealtimeClient.getInstance().removeListener(realtimeListener);
            realtimeRegistered = false;
        }
        super.removeNotify();
    }

    private static class SubjectOption {
        final long id;
        final String name;
        SubjectOption(long id, String name) { this.id = id; this.name = name; }
        @Override public String toString() { return name; }
    }

    private static class DataBundle {
        final JsonObject siswaPage;
        final JsonArray nilai;
        final JsonArray jadwal;
        final JsonArray ampu;
        final JsonArray kelas;
        DataBundle(JsonObject siswaPage, JsonArray nilai, JsonArray jadwal,
                   JsonArray ampu, JsonArray kelas) {
            this.siswaPage = siswaPage;
            this.nilai = nilai;
            this.jadwal = jadwal;
            this.ampu = ampu;
            this.kelas = kelas;
        }
    }
}
