package view.modul.akademik.jadwal;

import api.RealtimeClient;
import api.SiejaApi;
import worker.ApiWorker;
import view.component.PagerBar;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class KelolaJadwalPanel extends JPanel {

    private static final Color PRIMARY = new Color(35, 91, 174);
    private static final Color PRIMARY_DARK = new Color(25, 72, 145);
    private static final Color TEXT = new Color(42, 52, 68);
    private static final Color MUTED = new Color(125, 137, 154);
    private static final Color BORDER = new Color(211, 220, 233);
    private static final Color ROW_ALT = new Color(240, 245, 252);
    private static final Color SELECTED = new Color(229, 239, 255);
    private static final Color HEADER = new Color(35, 75, 135);

    private static final int PAGE_SIZE = 50;

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JTextField searchField = new JTextField(20);

    private final JComboBox<Choice> filterHari = new JComboBox<>();
    private final JComboBox<Choice> filterKelas = new JComboBox<>();
    private final JComboBox<Choice> filterAmpu = new JComboBox<>();

    private final JLabel statusLabel = new JLabel("Menghubungkan ke Application Tier...");
    private final PagerBar pagerBar = new PagerBar();

    private final JButton previousButton = new JButton("Sebelumnya");
    private final JButton nextButton = new JButton("Berikutnya");

    private final List<JsonObject> records = new ArrayList<>();
    private final List<JsonObject> visibleRecords = new ArrayList<>();
    private final List<Choice> hariOptions = new ArrayList<>();
    private final List<Choice> kelasOptions = new ArrayList<>();
    private final List<Choice> ampuOptions = new ArrayList<>();
    private final List<JsonObject> ampuRecords = new ArrayList<>();

    private int currentPage = 0;
    private boolean busy = false;
    private boolean backgroundRefresh = false;

    // Jadwal menampilkan nama guru/mapel/kelas/hari, jadi semua resource tsb dipantau.
    private static final java.util.Set<String> WATCHED = java.util.Set.of(
        "jadwal", "hari", "kelas", "ampu-mapel", "guru", "mapel"
    );
    private final javax.swing.Timer realtimeTimer = createRealtimeTimer();
    private final RealtimeClient.ChangeListener realtimeListener = (resource, action) -> {
        if (RealtimeClient.RESYNC.equals(resource) || WATCHED.contains(resource)) {
            realtimeTimer.restart();
        }
    };

    private javax.swing.Timer createRealtimeTimer() {
        javax.swing.Timer timer = new javax.swing.Timer(500, e -> {
            if (busy) {
                realtimeTimer.restart(); // sedang memuat/menyimpan: coba lagi sebentar lagi
                return;
            }
            backgroundRefresh = true;
            loadData();
        });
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
        realtimeTimer.stop();
        super.removeNotify();
    }

    public KelolaJadwalPanel() {
        setLayout(new BorderLayout(0, 16));
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        add(createHeading(), BorderLayout.NORTH);

        tableModel = new DefaultTableModel(
            new String[]{
                "Hari",
                "Jam Mulai",
                "Jam Selesai",
                "Kelas",
                "Guru",
                "Mata Pelajaran"
            }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        configureTable();

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(createToolbar(), BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(new LineBorder(BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        body.add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(0, 6));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(2, 1, 0, 0));

        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        statusLabel.setForeground(MUTED);

        pagerBar.setOnPageChange(page -> {
            currentPage = page - 1;
            renderTable();
        });

        JPanel statusInfo = new JPanel(new BorderLayout());
        statusInfo.setOpaque(false);
        statusInfo.add(statusLabel, BorderLayout.WEST);

        footer.add(pagerBar, BorderLayout.NORTH);
        footer.add(statusInfo, BorderLayout.SOUTH);

        body.add(footer, BorderLayout.SOUTH);
        add(body, BorderLayout.CENTER);

        installFilterListeners();

        SwingUtilities.invokeLater(this::loadData);
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel(new BorderLayout(0, 7));
        heading.setOpaque(false);
        heading.setBorder(new EmptyBorder(0, 0, 12, 0));

        JLabel title = new JLabel("Kelola Jadwal");
        title.setFont(new Font("Segoe UI", Font.BOLD, 25));
        title.setForeground(new Color(30, 55, 92));

        JLabel subtitle = new JLabel(
            "Mengatur jadwal berdasarkan hari, kelas, guru, dan mata pelajaran."
        );
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(MUTED);

        JPanel text = new JPanel(new BorderLayout(0, 7));
        text.setOpaque(false);
        text.add(title, BorderLayout.NORTH);
        text.add(subtitle, BorderLayout.CENTER);

        JPanel line = new JPanel();
        line.setBackground(BORDER);
        line.setPreferredSize(new Dimension(1, 1));

        heading.add(text, BorderLayout.CENTER);
        heading.add(line, BorderLayout.SOUTH);

        return heading;
    }

    private void configureTable() {
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXT);
        table.setBackground(Color.WHITE);
        table.setRowHeight(43);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(SELECTED);
        table.setSelectionForeground(PRIMARY);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        table.getTableHeader().setFont(
            new Font("Segoe UI", Font.BOLD, 13)
        );
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setBackground(HEADER);
        table.getTableHeader().setPreferredSize(new Dimension(0, 46));
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setResizingAllowed(false);

        javax.swing.table.DefaultTableCellRenderer headerRenderer =
            new javax.swing.table.DefaultTableCellRenderer();
        headerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        headerRenderer.setFont(new Font("Segoe UI", Font.BOLD, 13));
        headerRenderer.setForeground(Color.WHITE);
        headerRenderer.setBackground(HEADER);
        headerRenderer.setBorder(new EmptyBorder(0, 14, 0, 10));
        table.getTableHeader().setDefaultRenderer(headerRenderer);

        javax.swing.table.DefaultTableCellRenderer renderer =
            new javax.swing.table.DefaultTableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean selected,
                    boolean focus, int row, int column
                ) {
                    super.getTableCellRendererComponent(
                        t, value, selected, focus, row, column
                    );

                    setFont(new Font("Segoe UI", Font.PLAIN, 13));
                    setHorizontalAlignment(SwingConstants.CENTER);
                    setBorder(new EmptyBorder(0, 0, 0, 0));

                    if (selected) {
                        setBackground(SELECTED);
                        setForeground(PRIMARY);
                    } else {
                        setBackground(row % 2 == 0 ? Color.WHITE : ROW_ALT);
                        setForeground(TEXT);
                    }

                    return this;
                }
            };

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
            table.getColumnModel().getColumn(i).setPreferredWidth(
                i == 5 ? 190 : i == 4 ? 175 : 135
            );
        }
    }

    private JPanel createToolbar() {
        JPanel container = new JPanel();
        container.setOpaque(false);
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.setOpaque(false);

        JButton addButton = createButton("Tambah", true);
        JButton editButton = createButton("Ubah", false);
        JButton deleteButton = createButton("Hapus", false);
        JButton reloadButton = createButton("Muat Ulang", false);

        addButton.addActionListener(e -> showForm(false));
        editButton.addActionListener(e -> showForm(true));
        deleteButton.addActionListener(e -> deleteSelected());
        reloadButton.addActionListener(e -> loadData());

        actions.add(addButton);
        actions.add(editButton);
        actions.add(deleteButton);
        actions.add(reloadButton);

        JPanel filters = new JPanel(
            new FlowLayout(FlowLayout.LEFT, 10, 8)
        );
        filters.setOpaque(false);

        styleCombo(filterHari);
        styleCombo(filterKelas);
        styleCombo(filterAmpu);

        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        searchField.setPreferredSize(new Dimension(200, 36));
        searchField.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(BORDER, 1, true),
            new EmptyBorder(0, 12, 0, 12)
        ));

        filters.add(createFilterGroup("Hari", filterHari));
        filters.add(createFilterGroup("Kelas", filterKelas));
        filters.add(createFilterGroup("Pengampu", filterAmpu));

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        searchPanel.setOpaque(false);
        searchPanel.add(new JLabel("Cari:"));
        searchPanel.add(searchField);
        filters.add(searchPanel);

        container.add(actions);
        container.add(filters);

        return container;
    }

    private JPanel createFilterGroup(String label, JComboBox<Choice> combo) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);

        JLabel caption = new JLabel(label);
        caption.setFont(new Font("Segoe UI", Font.BOLD, 11));
        caption.setForeground(MUTED);

        panel.add(caption, BorderLayout.NORTH);
        panel.add(combo, BorderLayout.CENTER);

        return panel;
    }

    private JButton createButton(String text, boolean primary) {
        JButton button = new JButton(text);
        styleButton(button, primary);
        return button;
    }

    private void styleButton(JButton button, boolean primary) {
        button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setPreferredSize(new Dimension(
            button.getText().equals("Sebelumnya") ? 105 :
            button.getText().equals("Berikutnya") ? 95 :
            button.getText().equals("Muat Ulang") ? 95 : 76,
            36
        ));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);

        Color background = primary ? PRIMARY : Color.WHITE;
        Color foreground = primary ? Color.WHITE : PRIMARY;
        Color border = primary ? PRIMARY : BORDER;

        if (button.getText().equals("Hapus")) {
            background = new Color(255, 238, 238);
            foreground = new Color(190, 57, 57);
            border = new Color(245, 205, 205);
        } else if (button.getText().equals("Ubah")) {
            background = new Color(232, 241, 255);
            foreground = PRIMARY;
            border = new Color(190, 211, 242);
        }

        button.setBackground(background);
        button.setForeground(foreground);
        button.setBorder(new LineBorder(border, 1, true));
    }

    private void styleCombo(JComboBox<?> combo) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        combo.setPreferredSize(new Dimension(145, 36));
        combo.setBackground(Color.WHITE);
    }

    private void installFilterListeners() {
        Consumer<Object> refresh = value -> {
            currentPage = 0;
            renderTable();
        };

        filterHari.addActionListener(e -> refresh.accept(null));
        filterKelas.addActionListener(e -> refresh.accept(null));
        filterAmpu.addActionListener(e -> refresh.accept(null));

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                changed();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                changed();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                changed();
            }

            private void changed() {
                currentPage = 0;
                renderTable();
            }
        });
    }

    private void loadData() {
        if (busy) return;

        busy = true;
        final boolean silent = backgroundRefresh;
        backgroundRefresh = false;
        statusLabel.setText(silent ? "Menyinkronkan data..." : "Memuat data jadwal dan referensi...");

        ApiWorker.execute(() -> {
            JsonElement jadwal = SiejaApi.getInstance().jadwal.getAll();
            JsonElement hari = SiejaApi.getInstance().hari.getAll();
            JsonElement kelas = SiejaApi.getInstance().kelas.getAll();
            JsonElement ampu = SiejaApi.getInstance().ampuMapel.getAll();

            return new DataBundle(jadwal, hari, kelas, ampu);
        }, data -> {
            busy = false;

            records.clear();
            hariOptions.clear();
            kelasOptions.clear();
            ampuOptions.clear();
            ampuRecords.clear();

            records.addAll(toObjects(data.jadwal));
            ampuRecords.addAll(toObjects(data.ampu));

            for (JsonObject obj : toObjects(data.hari)) {
                hariOptions.add(new Choice(
                    getLong(obj, "id_hari"),
                    getString(obj, "nama")
                ));
            }

            for (JsonObject obj : toObjects(data.kelas)) {
                kelasOptions.add(new Choice(
                    getLong(obj, "id_kelas"),
                    getString(obj, "nama")
                ));
            }

            for (JsonObject obj : toObjects(data.ampu)) {
                ampuOptions.add(new Choice(
                    getLong(obj, "id_ampu"),
                    getString(obj, "nama_guru") + " - " +
                    getString(obj, "nama_mapel")
                ));
            }

            updateFilterOptions();
            renderTable();

            statusLabel.setText(
                "Berhasil memuat " + records.size() +
                " jadwal dari Application Tier."
            );
        }, error -> {
            busy = false;
            statusLabel.setText("Gagal memuat data jadwal.");
            if (silent) return; // refresh latar belakang: tanpa dialog
            JOptionPane.showMessageDialog(
                this,
                error.getMessage(),
                "Kesalahan API",
                JOptionPane.ERROR_MESSAGE
            );
        });
    }

    private List<JsonObject> toObjects(JsonElement element) {
        List<JsonObject> result = new ArrayList<>();

        if (element == null || !element.isJsonArray()) {
            return result;
        }

        JsonArray array = element.getAsJsonArray();

        for (JsonElement item : array) {
            if (item.isJsonObject()) {
                result.add(item.getAsJsonObject());
            }
        }

        return result;
    }

    private void updateFilterOptions() {
        // Simpan pilihan filter saat ini agar refresh realtime tidak mereset filter pengguna.
        long oldHari = selectedChoiceId(filterHari);
        long oldKelas = selectedChoiceId(filterKelas);
        long oldAmpu = selectedChoiceId(filterAmpu);

        setComboOptions(filterHari, hariOptions);
        setComboOptions(filterKelas, kelasOptions);
        setComboOptions(filterAmpu, ampuOptions);

        selectChoiceById(filterHari, oldHari);
        selectChoiceById(filterKelas, oldKelas);
        selectChoiceById(filterAmpu, oldAmpu);
    }

    private static long selectedChoiceId(JComboBox<Choice> combo) {
        Choice selected = (Choice) combo.getSelectedItem();
        return selected == null ? -1 : selected.id;
    }

    private static void selectChoiceById(JComboBox<Choice> combo, long id) {
        if (id == -1) return;

        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).id == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void setComboOptions(
        JComboBox<Choice> combo,
        List<Choice> options
    ) {
        combo.removeAllItems();
        combo.addItem(new Choice(-1, "Semua"));

        for (Choice choice : options) {
            combo.addItem(choice);
        }
    }

    private void renderTable() {
        visibleRecords.clear();

        Choice hari = (Choice) filterHari.getSelectedItem();
        Choice kelas = (Choice) filterKelas.getSelectedItem();
        Choice ampu = (Choice) filterAmpu.getSelectedItem();

        String keyword = searchField.getText()
            .trim()
            .toLowerCase();

        for (JsonObject obj : records) {
            if (hari != null && hari.id != -1 &&
                getLong(obj, "id_hari") != hari.id) {
                continue;
            }

            if (kelas != null && kelas.id != -1 &&
                getLong(obj, "id_kelas") != kelas.id) {
                continue;
            }

            if (ampu != null && ampu.id != -1 &&
                getLong(obj, "id_ampu") != ampu.id) {
                continue;
            }

            String searchable = (
                getString(obj, "nama_hari") + " " +
                getString(obj, "nama_kelas") + " " +
                getString(obj, "nama_guru") + " " +
                getString(obj, "nama_mapel") + " " +
                getString(obj, "waktu_mulai") + " " +
                getString(obj, "waktu_selesai")
            ).toLowerCase();

            if (!searchable.contains(keyword)) {
                continue;
            }

            visibleRecords.add(obj);
        }

        int totalPages = getTotalPages();

        if (currentPage >= totalPages) {
            currentPage = Math.max(0, totalPages - 1);
        }

        tableModel.setRowCount(0);

        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, visibleRecords.size());

        for (int i = start; i < end; i++) {
            JsonObject obj = visibleRecords.get(i);

            tableModel.addRow(new Object[]{
                getString(obj, "nama_hari"),
                getString(obj, "waktu_mulai"),
                getString(obj, "waktu_selesai"),
                getString(obj, "nama_kelas"),
                getString(obj, "nama_guru"),
                getString(obj, "nama_mapel")
            });
        }

        pagerBar.update(currentPage + 1, totalPages);

        statusLabel.setText(
            "Menampilkan " + visibleRecords.size() +
            " jadwal yang sesuai. Maksimal " + PAGE_SIZE +
            " data per halaman."
        );
    }

    private int getTotalPages() {
        return Math.max(
            1,
            (int) Math.ceil(visibleRecords.size() / (double) PAGE_SIZE)
        );
    }

    private void showForm(boolean edit) {
        int selected = table.getSelectedRow();

        if (edit && selected < 0) {
            JOptionPane.showMessageDialog(
                this,
                "Pilih jadwal yang ingin diubah terlebih dahulu."
            );
            return;
        }

        if (hariOptions.isEmpty() || kelasOptions.isEmpty()) {
            JOptionPane.showMessageDialog(
                this,
                "Data Hari atau Kelas belum tersedia.",
                "Data Belum Tersedia",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        if (ampuRecords.isEmpty()) {
            JOptionPane.showMessageDialog(
                this,
                "Belum ada data Ampu Mata Pelajaran.\n"
                    + "Atur penugasan guru di menu Ampu Mata Pelajaran terlebih dahulu.",
                "Data Belum Tersedia",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        JsonObject current = edit
            ? visibleRecords.get(currentPage * PAGE_SIZE + selected)
            : new JsonObject();

        JComboBox<Choice> hari = new JComboBox<>();
        JComboBox<Choice> kelas = new JComboBox<>();

        hariOptions.forEach(hari::addItem);
        kelasOptions.forEach(kelas::addItem);

        selectChoice(hari, getLong(current, "id_hari"));
        selectChoice(kelas, getLong(current, "id_kelas"));

        // ---- Jam mulai & jam selesai: dropdown jam (06-18) dan menit (per 5 menit) ----
        JComboBox<String> mulaiJam = createJamCombo();
        JComboBox<String> mulaiMenit = createMenitCombo();
        JComboBox<String> selesaiJam = createJamCombo();
        JComboBox<String> selesaiMenit = createMenitCombo();

        linkJamMenit(mulaiJam, mulaiMenit);
        linkJamMenit(selesaiJam, selesaiMenit);

        if (edit) {
            setTime(mulaiJam, mulaiMenit, getString(current, "waktu_mulai"));
            setTime(selesaiJam, selesaiMenit, getString(current, "waktu_selesai"));
        } else {
            selesaiJam.setSelectedIndex(1); // default 07:00 agar tidak sama dengan jam mulai
        }

        // ---- Guru & mata pelajaran: dropdown terpisah, saling menyesuaikan dengan data ampu_mapel ----
        JComboBox<Choice> guru = new JComboBox<>();
        JComboBox<Choice> mapel = new JComboBox<>();
        final boolean[] syncing = {false};

        syncAmpuCombos(guru, mapel, syncing);

        guru.addActionListener(e -> syncAmpuCombos(guru, mapel, syncing));
        mapel.addActionListener(e -> syncAmpuCombos(guru, mapel, syncing));

        if (edit) {
            long idAmpuSaatIni = getLong(current, "id_ampu");

            for (JsonObject ampuRecord : ampuRecords) {
                if (getLong(ampuRecord, "id_ampu") == idAmpuSaatIni) {
                    selectChoice(guru, getLong(ampuRecord, "id_guru"));
                    selectChoice(mapel, getLong(ampuRecord, "id_mapel"));
                    break;
                }
            }
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(new EmptyBorder(8, 8, 8, 8));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 7, 7, 7);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;

        addFormRow(form, gbc, 0, "Hari", hari);
        addFormRow(form, gbc, 1, "Jam Mulai", createTimePanel(mulaiJam, mulaiMenit));
        addFormRow(form, gbc, 2, "Jam Selesai", createTimePanel(selesaiJam, selesaiMenit));
        addFormRow(form, gbc, 3, "Kelas", kelas);
        addFormRow(form, gbc, 4, "Guru", guru);
        addFormRow(form, gbc, 5, "Mata Pelajaran", mapel);

        int result = JOptionPane.showConfirmDialog(
            this,
            form,
            edit ? "Ubah Jadwal" : "Tambah Jadwal",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        Choice selectedHari = (Choice) hari.getSelectedItem();
        Choice selectedKelas = (Choice) kelas.getSelectedItem();
        Choice selectedGuru = (Choice) guru.getSelectedItem();
        Choice selectedMapel = (Choice) mapel.getSelectedItem();

        if (selectedHari == null || selectedKelas == null) {
            JOptionPane.showMessageDialog(
                this,
                "Lengkapi semua pilihan jadwal."
            );
            return;
        }

        if (selectedGuru == null || selectedGuru.id < 0) {
            JOptionPane.showMessageDialog(this, "Pilih guru terlebih dahulu.");
            return;
        }

        if (selectedMapel == null || selectedMapel.id < 0) {
            JOptionPane.showMessageDialog(this, "Pilih mata pelajaran terlebih dahulu.");
            return;
        }

        long idAmpu = -1;

        for (JsonObject ampuRecord : ampuRecords) {
            if (getLong(ampuRecord, "id_guru") == selectedGuru.id
                    && getLong(ampuRecord, "id_mapel") == selectedMapel.id) {
                idAmpu = getLong(ampuRecord, "id_ampu");
                break;
            }
        }

        if (idAmpu < 0) {
            JOptionPane.showMessageDialog(
                this,
                "Guru tersebut belum mengampu mata pelajaran yang dipilih.",
                "Data Tidak Valid",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        String waktuMulai = mulaiJam.getSelectedItem() + ":" + mulaiMenit.getSelectedItem();
        String waktuSelesai = selesaiJam.getSelectedItem() + ":" + selesaiMenit.getSelectedItem();

        try {
            LocalTime start = LocalTime.parse(waktuMulai);
            LocalTime end = LocalTime.parse(waktuSelesai);

            if (!start.isBefore(end)) {
                JOptionPane.showMessageDialog(
                    this,
                    "Jam selesai harus lebih besar daripada jam mulai."
                );
                return;
            }
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(
                this,
                "Format jam tidak valid."
            );
            return;
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id_hari", selectedHari.id);
        payload.put("id_kelas", selectedKelas.id);
        payload.put("id_ampu", idAmpu);
        payload.put("waktu_mulai", waktuMulai);
        payload.put("waktu_selesai", waktuSelesai);

        long id = edit ? getLong(current, "id_jadwal") : -1;

        busy = true;
        statusLabel.setText("Menyimpan jadwal...");

        ApiWorker.execute(() -> edit
            ? SiejaApi.getInstance().jadwal.update(id, payload)
            : SiejaApi.getInstance().jadwal.create(payload),
            data -> {
                busy = false;
                JOptionPane.showMessageDialog(
                    this,
                    "Jadwal berhasil disimpan."
                );
                loadData();
            },
            error -> {
                busy = false;
                statusLabel.setText("Penyimpanan jadwal gagal.");

                JOptionPane.showMessageDialog(
                    this,
                    error.getMessage(),
                    "Gagal menyimpan",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        );
    }

    // ---------------------------------------------------------------
    // Helper dropdown jam / menit (hardcode, tidak dari database)
    // ---------------------------------------------------------------

    private static final int JAM_AWAL = 6;
    private static final int JAM_AKHIR = 18;
    private static final int INTERVAL_MENIT = 5;

    private JComboBox<String> createJamCombo() {
        JComboBox<String> combo = new JComboBox<>();

        for (int h = JAM_AWAL; h <= JAM_AKHIR; h++) {
            combo.addItem(String.format("%02d", h));
        }

        return combo;
    }

    private JComboBox<String> createMenitCombo() {
        JComboBox<String> combo = new JComboBox<>();

        for (int m = 0; m < 60; m += INTERVAL_MENIT) {
            combo.addItem(String.format("%02d", m));
        }

        return combo;
    }

    /** Pada jam terakhir (18) hanya menit 00 yang tersedia agar tidak melewati jam 18:00. */
    private void linkJamMenit(JComboBox<String> jam, JComboBox<String> menit) {
        jam.addActionListener(e -> {
            Object previous = menit.getSelectedItem();
            boolean jamAkhir = String.format("%02d", JAM_AKHIR).equals(jam.getSelectedItem());

            menit.removeAllItems();

            for (int m = 0; m < 60; m += INTERVAL_MENIT) {
                if (jamAkhir && m > 0) break;
                menit.addItem(String.format("%02d", m));
            }

            if (previous != null) {
                menit.setSelectedItem(previous);
            }
        });
    }

    private void setTime(JComboBox<String> jam, JComboBox<String> menit, String value) {
        if (value == null || value.length() < 5 || value.charAt(2) != ':') return;

        String h = value.substring(0, 2);
        String m = value.substring(3, 5);

        if (!comboContains(jam, h)) jam.addItem(h);
        jam.setSelectedItem(h);

        if (!comboContains(menit, m)) menit.addItem(m);
        menit.setSelectedItem(m);
    }

    private static boolean comboContains(JComboBox<String> combo, String value) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).equals(value)) return true;
        }

        return false;
    }

    private JPanel createTimePanel(JComboBox<String> jam, JComboBox<String> menit) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.gridx = 0;
        panel.add(jam, c);

        c.weightx = 0;
        c.gridx = 1;
        c.insets = new Insets(0, 6, 0, 6);
        panel.add(new JLabel(":"), c);

        c.weightx = 1;
        c.gridx = 2;
        c.insets = new Insets(0, 0, 0, 0);
        panel.add(menit, c);

        return panel;
    }

    // ---------------------------------------------------------------
    // Helper dropdown Guru <-> Mata Pelajaran (berdasarkan tabel ampu_mapel)
    // Pilih guru  -> daftar mapel hanya yang diampu guru tersebut.
    // Pilih mapel -> daftar guru hanya yang mengampu mapel tersebut.
    // Pilih "-- Pilih ... --" untuk mengosongkan filter.
    // ---------------------------------------------------------------

    private void syncAmpuCombos(
        JComboBox<Choice> guru,
        JComboBox<Choice> mapel,
        boolean[] syncing
    ) {
        if (syncing[0]) return;

        syncing[0] = true;

        try {
            Choice g = (Choice) guru.getSelectedItem();
            Choice m = (Choice) mapel.getSelectedItem();
            long guruId = g == null ? -1 : g.id;
            long mapelId = m == null ? -1 : m.id;

            Map<Long, String> guruItems = new LinkedHashMap<>();
            Map<Long, String> mapelItems = new LinkedHashMap<>();

            for (JsonObject record : ampuRecords) {
                long rg = getLong(record, "id_guru");
                long rm = getLong(record, "id_mapel");

                if (mapelId < 0 || rm == mapelId) {
                    guruItems.putIfAbsent(rg, getString(record, "nama_guru"));
                }

                if (guruId < 0 || rg == guruId) {
                    mapelItems.putIfAbsent(rm, getString(record, "nama_mapel"));
                }
            }

            fillChoiceCombo(guru, "-- Pilih Guru --", guruItems, guruId);
            fillChoiceCombo(mapel, "-- Pilih Mata Pelajaran --", mapelItems, mapelId);
        } finally {
            syncing[0] = false;
        }
    }

    private void fillChoiceCombo(
        JComboBox<Choice> combo,
        String placeholder,
        Map<Long, String> items,
        long selectedId
    ) {
        List<Choice> list = new ArrayList<>();
        items.forEach((id, label) -> list.add(new Choice(id, label)));
        list.sort((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.label, b.label));

        combo.removeAllItems();
        combo.addItem(new Choice(-1, placeholder));

        Choice toSelect = null;

        for (Choice choice : list) {
            combo.addItem(choice);

            if (choice.id == selectedId) {
                toSelect = choice;
            }
        }

        combo.setSelectedItem(toSelect == null ? combo.getItemAt(0) : toSelect);
    }

    private void addFormRow(
        JPanel panel,
        GridBagConstraints gbc,
        int row,
        String label,
        JComponent component
    ) {
        gbc.gridy = row;

        gbc.gridx = 0;
        gbc.weightx = 0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        component.setPreferredSize(new Dimension(240, 34));
        panel.add(component, gbc);
    }

    private void selectChoice(
        JComboBox<Choice> combo,
        long selectedId
    ) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            Choice choice = combo.getItemAt(i);

            if (choice.id == selectedId) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void deleteSelected() {
        int selected = table.getSelectedRow();

        if (selected < 0) {
            JOptionPane.showMessageDialog(
                this,
                "Pilih jadwal yang ingin dihapus terlebih dahulu."
            );
            return;
        }

        JsonObject current = visibleRecords.get(
            currentPage * PAGE_SIZE + selected
        );

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Yakin ingin menghapus jadwal terpilih?",
            "Konfirmasi Hapus",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        long id = getLong(current, "id_jadwal");

        busy = true;
        statusLabel.setText("Menghapus jadwal...");

        ApiWorker.execute(
            () -> SiejaApi.getInstance().jadwal.delete(id),
            data -> {
                busy = false;
                JOptionPane.showMessageDialog(
                    this,
                    "Jadwal berhasil dihapus."
                );
                loadData();
            },
            error -> {
                busy = false;
                statusLabel.setText("Penghapusan jadwal gagal.");

                JOptionPane.showMessageDialog(
                    this,
                    error.getMessage(),
                    "Gagal menghapus",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        );
    }

    private static String getString(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return "";
        }

        return obj.get(key).getAsString();
    }

    private static long getLong(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return -1;
        }

        try {
            return obj.get(key).getAsLong();
        } catch (Exception ex) {
            return -1;
        }
    }

    private static class Choice {
        final long id;
        final String label;

        Choice(long id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static class DataBundle {
        final JsonElement jadwal;
        final JsonElement hari;
        final JsonElement kelas;
        final JsonElement ampu;

        DataBundle(
            JsonElement jadwal,
            JsonElement hari,
            JsonElement kelas,
            JsonElement ampu
        ) {
            this.jadwal = jadwal;
            this.hari = hari;
            this.kelas = kelas;
            this.ampu = ampu;
        }
    }
}
