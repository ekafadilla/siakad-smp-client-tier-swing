package view.components;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionListener;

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
        this.title = title;
        this.reportMode = reportMode;
        this.endpoint = endpoint;
        this.idField = idField;
        this.fieldKeys = fieldKeys == null ? new String[0] : fieldKeys.clone();
        this.editKeys = editKeys == null ? new String[0] : editKeys.clone();
        this.reportEndpoint = reportEndpoint;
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
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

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
                setHorizontalAlignment(SwingConstants.LEFT);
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
        body.add(status, BorderLayout.SOUTH);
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
            new FlowLayout(FlowLayout.LEFT, 9, 0)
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
        search.setPreferredSize(new Dimension(275, 39));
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

                sorter.setRowFilter(
                    value.isEmpty()
                        ? null
                        : RowFilter.regexFilter(
                            "(?i)" + java.util.regex.Pattern.quote(value)
                        )
                );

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

        JPanel searchWrapper = new JPanel(new BorderLayout());
        searchWrapper.setOpaque(false);
        searchWrapper.add(search, BorderLayout.CENTER);

        toolbar.add(actions, BorderLayout.WEST);
        toolbar.add(searchWrapper, BorderLayout.EAST);

        toolbar.addComponentListener(new java.awt.event.ComponentAdapter() {
            private boolean compactMode = false;
            private boolean veryCompactMode = false;

            private void updateToolbarLayout() {
                int width = toolbar.getWidth();
                boolean compact = width < 720;
                boolean veryCompact = width < 460;

                if (compact == compactMode
                    && veryCompact == veryCompactMode) {
                    if (compact) {
                        search.setPreferredSize(new Dimension(
                            Math.max(180, width), 39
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
                            new FlowLayout(FlowLayout.LEFT, 9, 0)
                        );
                    }

                    search.setPreferredSize(new Dimension(
                        Math.max(180, width), 39
                    ));

                    toolbar.add(actions);
                    toolbar.add(searchWrapper);
                } else {
                    toolbar.setLayout(new BorderLayout(12, 0));

                    actions.setLayout(
                        new FlowLayout(FlowLayout.LEFT, 9, 0)
                    );

                    search.setPreferredSize(
                        new Dimension(275, 39)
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

    private JButton createButton(
        String text,
        ActionListener action,
        boolean primary
    ) {
        JButton button = new JButton(text);

        button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setPreferredSize(new Dimension(
            text.equals("Muat Ulang") ? 100 :
            text.equals("Muat Laporan") ? 105 :
            text.equals("Ekspor CSV") ? 105 : 88,
            39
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
                if (reportEndpoint.equals("jadwal")) return SiejaApi.getInstance().laporan.jadwalKelas(null);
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
            setStatus("Berhasil memuat " + records.size() + " data dari Application Tier.");
        }, error -> {
            busy = false;
            setStatus("Gagal memuat data: " + error.getMessage());
            JOptionPane.showMessageDialog(this, error.getMessage(), "Kesalahan API", JOptionPane.ERROR_MESSAGE);
        });
    }

    private void showForm(boolean edit) {
        if (endpoint == null || editKeys.length == 0) return;
        int selected = table.getSelectedRow();
        if (edit && selected < 0) {
            JOptionPane.showMessageDialog(this, "Pilih data yang ingin diubah terlebih dahulu.");
            return;
        }
        JsonObject current = edit ? records.get(table.convertRowIndexToModel(selected)) : new JsonObject();
        JPanel form = new JPanel(new java.awt.GridLayout(editKeys.length, 2, 8, 8));
        JTextField[] inputs = new JTextField[editKeys.length];
        for (int i=0; i<editKeys.length; i++) {
            String key = editKeys[i];
            form.add(new JLabel(labelFor(key)));
            inputs[i] = new JTextField(current.has(key) && !current.get(key).isJsonNull() ? current.get(key).getAsString() : "", 18);
            form.add(inputs[i]);
        }
        int result = JOptionPane.showConfirmDialog(this, form, edit ? "Ubah " + title : "Tambah " + title,
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;
        Map<String,Object> payload = new LinkedHashMap<>();
        for (int i=0; i<editKeys.length; i++) {
            String key = editKeys[i];
            String value = inputs[i].getText().trim();
            if (value.isEmpty()) { payload.put(key, null); continue; }
            if (key.startsWith("id_") || key.equals("wali_kelas")) {
                try { payload.put(key, Long.parseLong(value)); }
                catch (NumberFormatException ex) { JOptionPane.showMessageDialog(this, labelFor(key) + " harus berupa angka."); return; }
            } else if (key.startsWith("nilai_")) {
                try { payload.put(key, Double.parseDouble(value)); }
                catch (NumberFormatException ex) { JOptionPane.showMessageDialog(this, labelFor(key) + " harus berupa angka."); return; }
            } else payload.put(key, value);
        }
        long id = edit && current.has(idField) ? current.get(idField).getAsLong() : -1;
        busy = true;
        setStatus("Menyimpan data...");
        ApiWorker.execute(() -> edit
            ? SiejaApi.getInstance().client.put(endpoint + "?id=" + id, payload)
            : SiejaApi.getInstance().client.post(endpoint, payload),
            data -> { busy=false; JOptionPane.showMessageDialog(this, "Data berhasil disimpan."); loadData(); },
            error -> { busy=false; JOptionPane.showMessageDialog(this, error.getMessage(), "Gagal menyimpan", JOptionPane.ERROR_MESSAGE); setStatus("Penyimpanan gagal."); });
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