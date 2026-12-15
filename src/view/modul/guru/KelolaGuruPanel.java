package view.modul.guru;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import api.RealtimeClient;
import api.SiejaApi;
import view.component.PagerBar;
import worker.ApiWorker;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

public class KelolaGuruPanel extends JPanel {

    private static final Color PRIMARY = new Color(30, 78, 155);
    private static final Color TEXT = new Color(42, 52, 68);
    private static final Color MUTED = new Color(125, 137, 154);
    private static final Color BORDER = new Color(211, 220, 233);
    private static final Color ROW_ALT = new Color(240, 245, 252);
    private static final Color SELECTED = new Color(229, 239, 255);

    private final DefaultTableModel model;
    private final JTable table;
    private final List<Long> guruIds = new ArrayList<>();
    private boolean apiBusy = false;

    // Pagination & pencarian di sisi server
    private static final int PAGE_SIZE = 50;
    private final PagerBar pager = new PagerBar();
    private int page = 1;
    private int totalPages = 1;
    private int totalData = 0;
    private String searchText = "";
    private final JComboBox<String> genderFilter = new JComboBox<>(
        new String[]{"Semua Gender", "Laki-laki", "Perempuan"}
    );
    private boolean reloadPending = false;

    private final javax.swing.Timer searchTimer = once(350, e -> { page = 1; loadGuruFromApi(); });
    private final javax.swing.Timer realtimeTimer = once(300, e -> loadGuruFromApi());
    private final RealtimeClient.ChangeListener realtimeListener = (resource, action) -> {
        if (RealtimeClient.RESYNC.equals(resource) || "guru".equals(resource)) {
            realtimeTimer.restart();
        }
    };

    private static javax.swing.Timer once(int delay, java.awt.event.ActionListener listener) {
        javax.swing.Timer timer = new javax.swing.Timer(delay, listener);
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

    private final JButton editButton;
    private final JButton deleteButton;
    private final JButton reloadButton;
    private final JLabel countLabel;
    private final JLabel instructionLabel;

    public KelolaGuruPanel() {
        setLayout(new BorderLayout(0, 18));
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        model = new DefaultTableModel(
            new String[]{"NIP", "Nama Guru", "Jenis Kelamin"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };


        table = new JTable(model);

        editButton = createButton("Ubah", false);
        deleteButton = createButton("Hapus", false);
        reloadButton = createButton("Muat Ulang", false);
        reloadButton.addActionListener(e -> loadGuruFromApi());
        countLabel = new JLabel();
        instructionLabel = new JLabel(
            "Klik baris pada tabel untuk memilih data sebelum menekan Ubah atau Hapus."
        );

        configureTable();
        configureActions();

        add(createHeading(), BorderLayout.NORTH);
        add(createContent(), BorderLayout.CENTER);

        pager.setOnPageChange(p -> { page = p; loadGuruFromApi(); });
        updateCount();
        loadGuruFromApi();
    }

    private void loadGuruFromApi() {
        if (apiBusy) {
            reloadPending = true;
            return;
        }

        apiBusy = true;
        reloadPending = false;
        reloadButton.setEnabled(false);
        pager.setBusy(true);

        final int requestedPage = page;
        final String keyword = searchText;
        final String selectedGender =
            "Laki-laki".equals(genderFilter.getSelectedItem()) ? "L" :
            "Perempuan".equals(genderFilter.getSelectedItem()) ? "P" : "";

        ApiWorker.execute(
            () -> {
                Map<String, Object> filters = new LinkedHashMap<>();

                if (!selectedGender.isEmpty()) {
                    filters.put("jenis_kelamin", selectedGender);
                }

                return SiejaApi.getInstance().guru.getPage(
                    requestedPage, PAGE_SIZE, keyword, filters
                );
            },
            data -> {
                if (data == null || !data.isJsonObject()) {
                    updateCount();
                    return;
                }

                JsonObject result = data.getAsJsonObject();
                totalData = result.has("total") ? result.get("total").getAsInt() : 0;
                totalPages = Math.max(1,
                    result.has("total_pages") ? result.get("total_pages").getAsInt() : 1);

                if (requestedPage > totalPages) {
                    // Halaman sudah tidak ada (mis. data terakhir dihapus): muat halaman terakhir.
                    page = totalPages;
                    reloadPending = true;
                    return;
                }

                model.setRowCount(0);
                guruIds.clear();

                if (result.has("items") && result.get("items").isJsonArray()) {
                    for (JsonElement el : result.getAsJsonArray("items")) {
                        JsonObject o = el.getAsJsonObject();
                        guruIds.add(o.has("id_guru") ? o.get("id_guru").getAsLong() : -1L);
                        model.addRow(new Object[]{
                            value(o, "nip"), value(o, "nama"), value(o, "jenis_kelamin")
                        });
                    }
                }

                updateCount();
            },
            error -> JOptionPane.showMessageDialog(this, error.getMessage(),
                "Gagal memuat data guru", JOptionPane.ERROR_MESSAGE),
            () -> {
                apiBusy = false;
                pager.setBusy(false);
                reloadButton.setEnabled(true);

                if (reloadPending) {
                    loadGuruFromApi();
                }
            }
        );
    }

    private String value(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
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

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setForeground(Color.WHITE);
        header.setBackground(new Color(35, 75, 135));
        header.setPreferredSize(new Dimension(0, 46));
        header.setOpaque(true);
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);

        header.setDefaultRenderer(new DefaultTableCellRenderer() {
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
                setBackground(new Color(35, 75, 135));
                setBorder(new EmptyBorder(0, 14, 0, 10));
                setHorizontalAlignment(SwingConstants.CENTER);

                return this;
            }
        });

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(
                JTable t, Object value, boolean selected,
                boolean focus, int row, int column
            ) {
                super.getTableCellRendererComponent(
                    t, value, selected, focus, row, column
                );

                setFont(new Font("Segoe UI", Font.PLAIN, 13));
                setBorder(new EmptyBorder(0, 13, 0, 13));
                setHorizontalAlignment(SwingConstants.CENTER);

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
        }

        table.getColumnModel().getColumn(0).setPreferredWidth(270);
        table.getColumnModel().getColumn(1).setPreferredWidth(300);
        table.getColumnModel().getColumn(2).setPreferredWidth(180);

        table.getColumnModel().getColumn(2).setCellRenderer(
            centeredRenderer()
        );
    }

    private DefaultTableCellRenderer centeredRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(
                JTable t, Object value, boolean selected,
                boolean focus, int row, int column
            ) {
                super.getTableCellRendererComponent(
                    t, value, selected, focus, row, column
                );

                setHorizontalAlignment(SwingConstants.CENTER);
                setVerticalAlignment(SwingConstants.CENTER);
                setFont(new Font("Segoe UI", Font.PLAIN, 13));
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
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel(new BorderLayout(0, 7));
        heading.setOpaque(false);
        heading.setBorder(new EmptyBorder(0, 0, 17, 0));

        JLabel title = new JLabel("Kelola Data Guru");
        title.setFont(new Font("Segoe UI", Font.BOLD, 25));
        title.setForeground(new Color(30, 55, 92));

        JLabel description = new JLabel(
            "Tambah, ubah, hapus, dan cari data pendidik SMP pada aplikasi SIEJA."
        );
        description.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        description.setForeground(MUTED);

        JPanel text = new JPanel(new BorderLayout(0, 7));
        text.setOpaque(false);
        text.add(title, BorderLayout.NORTH);
        text.add(description, BorderLayout.CENTER);

        JPanel divider = new JPanel();
        divider.setBackground(BORDER);
        divider.setPreferredSize(new Dimension(1, 1));

        heading.add(text, BorderLayout.CENTER);
        heading.add(divider, BorderLayout.SOUTH);

        return heading;
    }

    private JPanel createContent() {
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);

        content.add(createToolbar(), BorderLayout.NORTH);

        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(Color.WHITE);
        tableCard.setBorder(new LineBorder(BORDER, 1, true));

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(14);

        tableCard.add(scroll, BorderLayout.CENTER);
        content.add(tableCard, BorderLayout.CENTER);
        content.add(createStatus(), BorderLayout.SOUTH);

        return content;
    }

    private JPanel createToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        JPanel actions = new JPanel(
            new FlowLayout(FlowLayout.LEFT, 6, 0)
        );
        actions.setOpaque(false);

        JButton addButton = createButton("Tambah", true);
        addButton.addActionListener(e -> addGuru());

        editButton.setEnabled(false);
        deleteButton.setEnabled(false);

        actions.add(addButton);
        actions.add(editButton);
        actions.add(deleteButton);
        actions.add(reloadButton);

        HintTextField search = new HintTextField(
            "Cari NIP atau nama guru..."
        );
        search.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        search.setForeground(TEXT);
        search.setPreferredSize(new Dimension(200, 36));
        search.setMinimumSize(new Dimension(100, 36));
        search.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(BORDER, 1, true),
            new EmptyBorder(0, 10, 0, 10)
        ));

        search.getDocument().addDocumentListener(new DocumentListener() {
            private void filter() {
                searchText = search.getText().trim();
                searchTimer.restart();
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                filter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filter();
            }
        });

        // Filter berdasarkan jenis kelamin
        genderFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        genderFilter.setForeground(TEXT);
        genderFilter.setPreferredSize(new Dimension(145, 36));
        genderFilter.setMinimumSize(new Dimension(105, 36));

        genderFilter.addActionListener(e -> {
            page = 1;
            loadGuruFromApi();
        });

        // Dropdown gender dan pencarian dalam satu wrapper
        JPanel searchWrapper = new JPanel(new BorderLayout(7, 0));
        searchWrapper.setOpaque(false);
        searchWrapper.add(genderFilter, BorderLayout.WEST);
        searchWrapper.add(search, BorderLayout.CENTER);

        toolbar.add(actions, BorderLayout.WEST);
        toolbar.add(searchWrapper, BorderLayout.EAST);

        toolbar.addComponentListener(new ComponentAdapter() {
            private int toolbarMode = -1;

            private void updateToolbarLayout() {
                int width = toolbar.getWidth();
                int newMode = width < 500 ? 2 : (width < 900 ? 1 : 0);

                if (newMode == toolbarMode) {
                    return;
                }

                toolbarMode = newMode;
                toolbar.removeAll();

                if (newMode == 2) {
                    toolbar.setLayout(new GridLayout(2, 1, 0, 7));
                    actions.setLayout(new FlowLayout(
                        FlowLayout.LEFT, 5, 0
                    ));

                    addButton.setPreferredSize(new Dimension(76, 34));
                    editButton.setPreferredSize(new Dimension(68, 34));
                    deleteButton.setPreferredSize(new Dimension(68, 34));
                    reloadButton.setPreferredSize(new Dimension(92, 34));
                    search.setPreferredSize(new Dimension(160, 34));
                    genderFilter.setPreferredSize(new Dimension(125, 34));

                    toolbar.add(actions);
                    toolbar.add(searchWrapper);

                } else if (newMode == 1) {
                    toolbar.setLayout(new GridLayout(2, 1, 0, 7));
                    actions.setLayout(new FlowLayout(
                        FlowLayout.LEFT, 6, 0
                    ));

                    addButton.setPreferredSize(new Dimension(88, 35));
                    editButton.setPreferredSize(new Dimension(76, 35));
                    deleteButton.setPreferredSize(new Dimension(76, 35));
                    reloadButton.setPreferredSize(new Dimension(105, 35));
                    search.setPreferredSize(new Dimension(200, 35));
                    genderFilter.setPreferredSize(new Dimension(145, 36));

                    toolbar.add(actions);
                    toolbar.add(searchWrapper);

                } else {
                    toolbar.setLayout(new BorderLayout(8, 0));
                    actions.setLayout(new FlowLayout(
                        FlowLayout.LEFT, 6, 0
                    ));

                    addButton.setPreferredSize(new Dimension(76, 36));
                    editButton.setPreferredSize(new Dimension(76, 36));
                    deleteButton.setPreferredSize(new Dimension(76, 36));
                    reloadButton.setPreferredSize(new Dimension(112, 39));
                    search.setPreferredSize(new Dimension(275, 39));
                    genderFilter.setPreferredSize(new Dimension(165, 39));

                    toolbar.add(actions, BorderLayout.WEST);
                    toolbar.add(searchWrapper, BorderLayout.EAST);
                }

                toolbar.revalidate();
                toolbar.repaint();
            }

            @Override
            public void componentResized(ComponentEvent e) {
                updateToolbarLayout();
            }

            @Override
            public void componentShown(ComponentEvent e) {
                updateToolbarLayout();
            }
        });

        return toolbar;
    }

    private JPanel createStatus() {
        JPanel status = new JPanel(new BorderLayout(0, 6));
        status.setOpaque(false);
        status.setBorder(new EmptyBorder(2, 1, 0, 0));

        countLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        countLabel.setForeground(MUTED);

        instructionLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        instructionLabel.setForeground(MUTED);

        JPanel statusInfo = new JPanel(new BorderLayout());
        statusInfo.setOpaque(false);
        statusInfo.add(countLabel, BorderLayout.WEST);
        statusInfo.add(instructionLabel, BorderLayout.EAST);

        status.add(pager, BorderLayout.NORTH);
        status.add(statusInfo, BorderLayout.SOUTH);

        return status;
    }

    private JButton createButton(String text, boolean primary) {
        JButton button = new JButton(text);

        button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setPreferredSize(new Dimension(
            76, 36
        ));
        button.setFocusPainted(false);
        button.setBorderPainted(true);
        button.setContentAreaFilled(true);
        button.setOpaque(true);
        button.setCursor(new java.awt.Cursor(
            java.awt.Cursor.HAND_CURSOR
        ));
        button.setRolloverEnabled(false);

        if (primary) {
            button.setBackground(new Color(35, 91, 174));
            button.setForeground(Color.WHITE);
            button.setBorder(new LineBorder(
                new Color(35, 91, 174), 1, true
            ));
        } else if (text.equals("Muat Ulang")) {
            button.setBackground(new Color(235, 243, 250));
            button.setForeground(new Color(48, 91, 130));
            button.setBorder(new LineBorder(new Color(195, 213, 229), 1, true));
        } else if (text.equals("Ubah")) {
            button.setBackground(new Color(232, 241, 255));
            button.setForeground(new Color(35, 91, 174));
            button.setBorder(new LineBorder(
                new Color(190, 211, 242), 1, true
            ));
        } else {
            button.setBackground(new Color(255, 238, 238));
            button.setForeground(new Color(190, 57, 57));
            button.setBorder(new LineBorder(
                new Color(245, 205, 205), 1, true
            ));
        }

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (!button.isEnabled()) return;

                if (primary) {
                    button.setBackground(new Color(25, 72, 145));
                } else if (text.equals("Muat Ulang")) {
                    button.setBackground(new Color(220, 234, 246));
                } else if (text.equals("Ubah")) {
                    button.setBackground(new Color(215, 230, 252));
                } else {
                    button.setBackground(new Color(255, 222, 222));
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (primary) {
                    button.setBackground(new Color(35, 91, 174));
                } else if (text.equals("Muat Ulang")) {
                    button.setBackground(new Color(235, 243, 250));
                } else if (text.equals("Ubah")) {
                    button.setBackground(new Color(232, 241, 255));
                } else {
                    button.setBackground(new Color(255, 238, 238));
                }
            }
        });

        return button;
    }

    private void configureActions() {
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean selected = table.getSelectedRow() >= 0;
                editButton.setEnabled(selected);
                deleteButton.setEnabled(selected);
            }
        });

        editButton.addActionListener(e -> editGuru());
        deleteButton.addActionListener(e -> deleteGuru());
    }

    private void addGuru() {
        JTextField nip = new JTextField();
        JTextField name = new JTextField();

        JComboBox<String> gender = new JComboBox<>(
            new String[]{"L", "P"}
        );

        JPanel form = createForm(nip, name, gender);

        int result = JOptionPane.showConfirmDialog(
            this, form, "Tambah Data Guru",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String newNip = nip.getText().trim();
        String newName = name.getText().trim();

        if (newNip.isEmpty() || newName.isEmpty()) {
            showMessage("NIP dan nama guru wajib diisi.");
            return;
        }

        if (findNip(newNip) >= 0) {
            showMessage("NIP tersebut sudah digunakan.");
            return;
        }

        Map<String,Object> payload = new LinkedHashMap<>();
        payload.put("nip", newNip);
        payload.put("nama", newName);
        payload.put("jenis_kelamin", gender.getSelectedItem());
        apiBusy = true;
        ApiWorker.execute(() -> SiejaApi.getInstance().guru.create(payload), data -> {
            apiBusy = false;
            showMessage("Data guru berhasil ditambahkan.");
            loadGuruFromApi();
        }, error -> {
            apiBusy = false;
            JOptionPane.showMessageDialog(this, error.getMessage(), "Gagal menambah guru", JOptionPane.ERROR_MESSAGE);
        });
    }

    private void editGuru() {
        int selected = table.getSelectedRow();

        if (selected < 0) {
            return;
        }

        int row = table.convertRowIndexToModel(selected);

        JTextField nip = new JTextField(
            model.getValueAt(row, 0).toString()
        );

        JTextField name = new JTextField(
            model.getValueAt(row, 1).toString()
        );

        JComboBox<String> gender = new JComboBox<>(
            new String[]{"L", "P"}
        );

        gender.setSelectedItem(model.getValueAt(row, 2));

        JPanel form = createForm(nip, name, gender);

        int result = JOptionPane.showConfirmDialog(
            this, form, "Ubah Data Guru",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String newNip = nip.getText().trim();
        String newName = name.getText().trim();

        if (newNip.isEmpty() || newName.isEmpty()) {
            showMessage("NIP dan nama guru wajib diisi.");
            return;
        }

        int duplicate = findNip(newNip);

        if (duplicate >= 0 && duplicate != row) {
            showMessage("NIP tersebut sudah digunakan.");
            return;
        }

        if (row >= guruIds.size() || guruIds.get(row) < 1) {
            showMessage("ID guru tidak tersedia. Muat ulang data terlebih dahulu."); return;
        }
        Map<String,Object> payload = new LinkedHashMap<>();
        payload.put("nip", newNip);
        payload.put("nama", newName);
        payload.put("jenis_kelamin", gender.getSelectedItem());
        long id = guruIds.get(row);
        apiBusy = true;
        ApiWorker.execute(() -> SiejaApi.getInstance().guru.update(id, payload), data -> {
            apiBusy = false; showMessage("Data guru berhasil diperbarui."); loadGuruFromApi();
        }, error -> {
            apiBusy = false;
            JOptionPane.showMessageDialog(this, error.getMessage(), "Gagal mengubah guru", JOptionPane.ERROR_MESSAGE);
        });
    }

    private void deleteGuru() {
        int selected = table.getSelectedRow();

        if (selected < 0) {
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Yakin ingin menghapus data guru yang dipilih?",
            "Konfirmasi Hapus",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (confirm == JOptionPane.YES_OPTION) {
            int row = table.convertRowIndexToModel(selected);
            if (row >= guruIds.size() || guruIds.get(row) < 1) {
                showMessage("ID guru tidak tersedia."); return;
            }
            long id = guruIds.get(row);
            apiBusy = true;
            ApiWorker.execute(() -> SiejaApi.getInstance().guru.delete(id), data -> {
                apiBusy = false; showMessage("Data guru berhasil dihapus."); loadGuruFromApi();
            }, error -> {
                apiBusy = false;
                JOptionPane.showMessageDialog(this, error.getMessage(), "Gagal menghapus guru", JOptionPane.ERROR_MESSAGE);
            });
        }
    }

    private JPanel createForm(
        JTextField nip,
        JTextField name,
        JComboBox<String> gender
    ) {
        JPanel form = new JPanel(new GridLayout(0, 2, 12, 12));
        form.setBorder(new EmptyBorder(12, 8, 12, 8));
        form.setPreferredSize(new Dimension(350, 125));
        form.setBackground(Color.WHITE);

        form.add(new JLabel("NIP"));
        form.add(nip);

        form.add(new JLabel("Nama Guru"));
        form.add(name);

        form.add(new JLabel("Jenis Kelamin"));
        form.add(gender);

        return form;
    }

    private int findNip(String nip) {
        for (int i = 0; i < model.getRowCount(); i++) {
            if (model.getValueAt(i, 0).toString()
                .equalsIgnoreCase(nip)) {
                return i;
            }
        }

        return -1;
    }

    private void updateCount() {
        pager.update(page, totalPages);

        String total = String.format("%,d", totalData).replace(',', '.');
        String suffix = searchText.isEmpty() ? "" : " (hasil pencarian)";

        countLabel.setText(
            "Menampilkan " + model.getRowCount() + " dari " + total
                + " data" + suffix
        );
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(
            this, message, "Informasi Data Guru",
            JOptionPane.INFORMATION_MESSAGE
        );
    }

    private static class HintTextField extends JTextField {
        private final String hint;

        HintTextField(String hint) {
            this.hint = hint;
        }

        @Override
        protected void paintComponent(java.awt.Graphics graphics) {
            super.paintComponent(graphics);

            if (getText().isEmpty() && !isFocusOwner()) {
                java.awt.Graphics2D g =
                    (java.awt.Graphics2D) graphics.create();

                g.setRenderingHint(
                    java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON
                );

                java.awt.Insets insets = getInsets();
                g.setColor(new Color(158, 168, 183));
                g.setFont(getFont());

                g.drawString(
                    hint,
                    insets.left,
                    getHeight() / 2
                        + g.getFontMetrics().getAscent() / 2 - 2
                );

                g.dispose();
            }
        }
    }
}
