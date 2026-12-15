
package view.modul.akademik.kelas;

import api.SiejaApi;
import controller.KelasController;
import worker.ApiWorker;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class KelolaKelasPanel extends JPanel {

    private static final Color PRIMARY = new Color(30, 78, 155);
    private static final Color BORDER = new Color(211, 220, 233);
    private static final Color TEXT = new Color(42, 52, 68);
    private static final Color ROW_ALT = new Color(240, 245, 252);

    private final KelasController controller;

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final List<JsonObject> records = new ArrayList<>();

    private JLabel status;

    private boolean busy = false;

    private static final String[] TINGKAT = {
        "VII", "VIII", "IX"
    };

    public KelolaKelasPanel() {

        controller = new KelasController(
            SiejaApi.getInstance().kelas
        );

        setLayout(new BorderLayout(0, 18));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        add(createHeading(), BorderLayout.NORTH);

        tableModel = new DefaultTableModel(
            new String[]{
                "Nama Kelas",
                "Tingkat",
                "Wali Kelas"
            }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);

        configureTable();

        add(createContent(), BorderLayout.CENTER);

        status = new JLabel("Memuat data kelas...");
        status.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        status.setForeground(new Color(125, 137, 154));

        add(status, BorderLayout.SOUTH);

        loadData();
    }

    private JPanel createHeading() {

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Color.WHITE);

        JLabel title = new JLabel("Kelola Kelas");
        title.setFont(new Font("Segoe UI", Font.BOLD, 25));
        title.setForeground(TEXT);

        JLabel description = new JLabel(
            "Mengelola rombongan belajar dan wali kelas."
        );
        description.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        description.setForeground(new Color(125, 137, 154));

        content.add(title);
        content.add(Box.createVerticalStrut(7));
        content.add(description);

        panel.add(content, BorderLayout.CENTER);

        JPanel separator = new JPanel();
        separator.setPreferredSize(new Dimension(0, 1));
        separator.setBackground(BORDER);

        panel.add(separator, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createContent() {

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Color.WHITE);

        JPanel actions = new JPanel(new FlowLayout(
            FlowLayout.LEFT, 7, 0
        ));
        actions.setBackground(Color.WHITE);

        actions.add(createButton(
            "Tambah",
            PRIMARY,
            Color.WHITE,
            e -> showForm(false)
        ));

        actions.add(createButton(
            "Ubah",
            new Color(220, 235, 250),
            PRIMARY,
            e -> showForm(true)
        ));

        actions.add(createButton(
            "Hapus",
            new Color(255, 238, 238),
            new Color(180, 55, 55),
            e -> deleteSelected()
        ));

        actions.add(createButton(
            "Muat Ulang",
            Color.WHITE,
            PRIMARY,
            e -> loadData()
        ));

        panel.add(actions, BorderLayout.NORTH);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER));
        scrollPane.getViewport().setBackground(Color.WHITE);

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JButton createButton(
        String text,
        Color background,
        Color foreground,
        java.awt.event.ActionListener action
    ) {

        JButton button = new JButton(text);

        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setForeground(foreground);
        button.setBackground(background);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        button.setCursor(Cursor.getPredefinedCursor(
            Cursor.HAND_CURSOR
        ));

        button.addActionListener(action);

        return button;
    }

    private void configureTable() {

        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXT);
        table.setBackground(Color.WHITE);
        table.setRowHeight(43);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(
            ListSelectionModel.SINGLE_SELECTION
        );
        table.setSelectionBackground(
            new Color(229, 239, 255)
        );
        table.setSelectionForeground(PRIMARY);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));

        table.getTableHeader().setFont(
            new Font("Segoe UI", Font.BOLD, 13)
        );
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setBackground(
            new Color(35, 75, 135)
        );
        table.getTableHeader().setPreferredSize(
            new Dimension(0, 46)
        );
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setResizingAllowed(false);

        DefaultTableCellRenderer renderer =
            new DefaultTableCellRenderer() {

                @Override
                public Component getTableCellRendererComponent(
                    JTable table,
                    Object value,
                    boolean selected,
                    boolean focus,
                    int row,
                    int column
                ) {

                    super.getTableCellRendererComponent(
                        table, value, selected, focus, row, column
                    );

                    setHorizontalAlignment(
                        SwingConstants.CENTER
                    );

                    setBorder(BorderFactory.createEmptyBorder(
                        0, 10, 0, 10
                    ));

                    if (selected) {
                        setBackground(
                            new Color(229, 239, 255)
                        );
                        setForeground(PRIMARY);
                    } else {
                        setBackground(
                            row % 2 == 0
                                ? Color.WHITE
                                : ROW_ALT
                        );
                        setForeground(TEXT);
                    }

                    return this;
                }
            };

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel()
                .getColumn(i)
                .setCellRenderer(renderer);
        }
    }

    private void loadData() {

        if (busy) return;

        busy = true;
        status.setText("Memuat data kelas...");

        ApiWorker.execute(
            () -> controller.getAll(),

            data -> {

                busy = false;

                records.clear();
                tableModel.setRowCount(0);

                if (data != null && data.isJsonArray()) {

                    JsonArray array = data.getAsJsonArray();

                    for (JsonElement element : array) {

                        if (!element.isJsonObject()) continue;

                        JsonObject kelas = element.getAsJsonObject();

                        records.add(kelas);

                        tableModel.addRow(new Object[]{
                            getString(kelas, "nama"),
                            getString(kelas, "tingkat"),
                            getString(kelas, "nama_wali_kelas")
                        });
                    }
                }

                status.setText(
                    "Berhasil memuat " + records.size() + " data kelas."
                );
            },

            error -> {

                busy = false;

                status.setText(
                    "Gagal memuat data kelas: " + error.getMessage()
                );

                JOptionPane.showMessageDialog(
                    this,
                    error.getMessage(),
                    "Kesalahan",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        );
    }

    private void showForm(boolean edit) {

        if (busy) return;

        JsonObject current = new JsonObject();

        if (edit) {

            int selected = table.getSelectedRow();

            if (selected < 0) {

                JOptionPane.showMessageDialog(
                    this,
                    "Pilih kelas yang ingin diubah terlebih dahulu.",
                    "Peringatan",
                    JOptionPane.WARNING_MESSAGE
                );

                return;
            }

            int modelRow = table.convertRowIndexToModel(selected);
            current = records.get(modelRow);
        }

        status.setText("Memuat daftar guru...");

        busy = true;

        final JsonObject selectedClass = current;

        ApiWorker.execute(
            () -> SiejaApi.getInstance().guru.getAll(),

            guruData -> {

                busy = false;

                if (guruData == null || !guruData.isJsonArray()
                        || guruData.getAsJsonArray().isEmpty()) {

                    JOptionPane.showMessageDialog(
                        this,
                        "Data guru belum tersedia.\n\n"
                        + "Silakan tambahkan data guru terlebih dahulu "
                        + "sebelum membuat kelas baru.",
                        "Data Guru Kosong",
                        JOptionPane.WARNING_MESSAGE
                    );

                    status.setText("Data guru belum tersedia.");
                    return;
                }

                showClassDialog(edit, selectedClass, guruData.getAsJsonArray());
            },

            error -> {

                busy = false;

                status.setText("Gagal memuat data guru.");

                JOptionPane.showMessageDialog(
                    this,
                    "Gagal mengambil daftar guru:\n"
                    + error.getMessage(),
                    "Kesalahan",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        );
    }

    private void showClassDialog(
        boolean edit,
        JsonObject current,
        JsonArray guruData
    ) {

        JTextField namaField = new JTextField(18);

        JComboBox<String> tingkatCombo =
            new JComboBox<>(TINGKAT);

        JComboBox<GuruOption> waliCombo =
            new JComboBox<>();

        List<GuruOption> guruOptions = new ArrayList<>();

        for (JsonElement element : guruData) {

            if (!element.isJsonObject()) continue;

            JsonObject guru = element.getAsJsonObject();

            if (!guru.has("id_guru")
                    || guru.get("id_guru").isJsonNull()
                    || !guru.has("nama")
                    || guru.get("nama").isJsonNull()) {
                continue;
            }

            GuruOption option = new GuruOption(
                guru.get("id_guru").getAsLong(),
                guru.get("nama").getAsString()
            );

            guruOptions.add(option);
            waliCombo.addItem(option);
        }

        if (guruOptions.isEmpty()) {

            JOptionPane.showMessageDialog(
                this,
                "Tidak ditemukan data guru yang valid.\n"
                + "Tambahkan data guru terlebih dahulu.",
                "Data Guru Tidak Valid",
                JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        if (edit) {

            namaField.setText(getString(current, "nama"));

            String tingkat = getString(current, "tingkat");

            tingkatCombo.setSelectedItem(tingkat);

            if (current.has("wali_kelas")
                    && !current.get("wali_kelas").isJsonNull()) {

                long waliId = current.get("wali_kelas").getAsLong();

                for (GuruOption option : guruOptions) {

                    if (option.id == waliId) {
                        waliCombo.setSelectedItem(option);
                        break;
                    }
                }
            }
        }

        JPanel form = new JPanel(
            new GridLayout(3, 2, 10, 12)
        );

        form.setPreferredSize(new Dimension(430, 115));

        form.add(new JLabel("NAMA"));

        form.add(namaField);

        form.add(new JLabel("TINGKAT"));

        form.add(tingkatCombo);

        form.add(new JLabel("WALI KELAS"));

        form.add(waliCombo);

        int result = JOptionPane.showConfirmDialog(
            this,
            form,
            edit ? "Ubah Kelola Kelas" : "Tambah Kelola Kelas",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) return;

        String nama = namaField.getText().trim();

        String tingkat = (String) tingkatCombo.getSelectedItem();

        GuruOption wali = (GuruOption) waliCombo.getSelectedItem();

        if (nama.isEmpty()) {

            JOptionPane.showMessageDialog(
                this,
                "Nama kelas wajib diisi.",
                "Validasi",
                JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        if (wali == null) {

            JOptionPane.showMessageDialog(
                this,
                "Wali kelas wajib dipilih.",
                "Validasi",
                JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        Map<String, Object> payload = new LinkedHashMap<>();

        payload.put("nama", nama);
        payload.put("tingkat", tingkat);
        payload.put("wali_kelas", wali.id);

        saveData(edit, current, payload);
    }

    private void saveData(
        boolean edit,
        JsonObject current,
        Map<String, Object> payload
    ) {

        if (busy) return;

        busy = true;

        status.setText(
            edit ? "Memperbarui data kelas..." : "Menambahkan kelas..."
        );

        ApiWorker.execute(

            () -> {

                if (edit) {

                    long id = current.get("id_kelas").getAsLong();

                    return controller.update(id, payload);
                }

                return controller.create(payload);
            },

            result -> {

                busy = false;

                JOptionPane.showMessageDialog(
                    this,
                    edit
                        ? "Data kelas berhasil diperbarui."
                        : "Kelas berhasil ditambahkan.",
                    "Informasi",
                    JOptionPane.INFORMATION_MESSAGE
                );

                loadData();
            },

            error -> {

                busy = false;

                JOptionPane.showMessageDialog(
                    this,
                    "Gagal menyimpan data kelas:\n"
                    + error.getMessage(),
                    "Kesalahan",
                    JOptionPane.ERROR_MESSAGE
                );

                status.setText("Gagal menyimpan data kelas.");
            }
        );
    }

    private void deleteSelected() {

        if (busy) return;

        int selected = table.getSelectedRow();

        if (selected < 0) {

            JOptionPane.showMessageDialog(
                this,
                "Pilih kelas yang ingin dihapus terlebih dahulu.",
                "Peringatan",
                JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        int modelRow = table.convertRowIndexToModel(selected);

        JsonObject current = records.get(modelRow);

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Apakah kamu yakin ingin menghapus kelas "
            + getString(current, "nama") + "?",
            "Konfirmasi Hapus",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (confirm != JOptionPane.YES_OPTION) return;

        long id = current.get("id_kelas").getAsLong();

        busy = true;

        status.setText("Menghapus data kelas...");

        ApiWorker.execute(
            () -> controller.delete(id),

            result -> {

                busy = false;

                JOptionPane.showMessageDialog(
                    this,
                    "Data kelas berhasil dihapus.",
                    "Informasi",
                    JOptionPane.INFORMATION_MESSAGE
                );

                loadData();
            },

            error -> {

                busy = false;

                JOptionPane.showMessageDialog(
                    this,
                    "Gagal menghapus data kelas:\n"
                    + error.getMessage(),
                    "Kesalahan",
                    JOptionPane.ERROR_MESSAGE
                );

                status.setText("Gagal menghapus data kelas.");
            }
        );
    }

    private String getString(JsonObject object, String key) {

        if (object == null
                || !object.has(key)
                || object.get(key).isJsonNull()) {
            return "";
        }

        return object.get(key).getAsString();
    }

    private static class GuruOption {

        private final long id;
        private final String nama;

        public GuruOption(long id, String nama) {
            this.id = id;
            this.nama = nama;
        }

        @Override
        public String toString() {
            return nama;
        }
    }
}
