package view.modul.siswa;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.regex.Pattern;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import api.RealtimeClient;
import api.SiejaApi;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import view.component.PagerBar;
import worker.ApiWorker;

import javax.swing.BorderFactory;
import javax.swing.JButton;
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
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicButtonUI;

public class KelolaSiswaPanel extends JPanel {

    private static final Color PRIMARY = new Color(30, 78, 155);
    private static final Color PRIMARY_DARK = new Color(24, 63, 128);
    private static final Color TEXT = new Color(42, 52, 68);
    private static final Color MUTED = new Color(125, 137, 154);
    private static final Color BORDER = new Color(211, 220, 233);
    private static final Color SURFACE = Color.WHITE;
    private static final Color ROW_ALT = new Color(240, 245, 252);
    private static final Color SELECTED = new Color(229, 239, 255);

    private final DefaultTableModel model;
    private final JTable table;

    private final JButton editButton;
    private final JButton deleteButton;
    private final JButton reloadButton;
    private final JLabel countLabel;
    private final List<Long> rowIds = new ArrayList<>();
    private final List<ClassOption> classOptions = new ArrayList<>();
    private final JComboBox<ClassOption> classFilter = new JComboBox<>();
    private Long selectedClassFilterId = null;
    private boolean updatingClassFilter = false;
    private boolean loading = false;

    // Pagination & pencarian di sisi server
    private static final int PAGE_SIZE = 50;
    private final PagerBar pager = new PagerBar();
    private int page = 1;
    private int totalPages = 1;
    private int totalData = 0;
    private String searchText = "";
    private boolean reloadPending = false;

    private final Timer searchTimer = once(350, e -> { page = 1; loadStudents(); });
    private final Timer realtimeTimer = once(300, e -> loadStudents());
    private final RealtimeClient.ChangeListener realtimeListener = (resource, action) -> {
        boolean resync = RealtimeClient.RESYNC.equals(resource);

        if (resync || "kelas".equals(resource)) {
            loadReferenceClasses();
        }

        if (resync || "siswa".equals(resource) || "kelas".equals(resource)) {
            realtimeTimer.restart();
        }
    };

    private static Timer once(int delay, java.awt.event.ActionListener listener) {
        Timer timer = new Timer(delay, listener);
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

    public KelolaSiswaPanel() {
        setLayout(new BorderLayout(0, 18));
        setBackground(new Color(255, 255, 255));
        setBorder(new EmptyBorder(24, 24, 24, 24));

        model = new DefaultTableModel(
            new String[]{"NISN", "Nama Siswa", "L/P", "Kelas"}, 0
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
        reloadButton.addActionListener(e -> { loadReferenceClasses(); loadStudents(); });
        countLabel = new JLabel();

        configureTable();
        configureActions();
        pager.setOnPageChange(p -> { page = p; loadStudents(); });

        classFilter.addActionListener(e -> {
            if (updatingClassFilter) return;

            ClassOption selected = (ClassOption) classFilter.getSelectedItem();
            Long nextId = selected == null || selected.id == 0
                ? null : selected.id;

            if (selectedClassFilterId == null
                    ? nextId != null
                    : !selectedClassFilterId.equals(nextId)) {
                selectedClassFilterId = nextId;
                page = 1;
                loadStudents();
            }
        });
        loadReferenceClasses();
        loadStudents();

        add(createHeading(), BorderLayout.NORTH);
        add(createContent(), BorderLayout.CENTER);

        updateCount();
    }

    private void configureTable() {
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXT);
        table.setBackground(SURFACE);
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
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);

        DefaultTableCellRenderer cellRenderer =
            new DefaultTableCellRenderer() {
                @Override
                public java.awt.Component getTableCellRendererComponent(
                    JTable table,
                    Object value,
                    boolean isSelected,
                    boolean hasFocus,
                    int row,
                    int column
                ) {
                    super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column
                    );

                    setFont(new Font("Segoe UI", Font.PLAIN, 13));
                    setHorizontalAlignment(SwingConstants.CENTER);
                    setBorder(new EmptyBorder(0, 13, 0, 13));

                    if (isSelected) {
                        setBackground(SELECTED);
                        setForeground(PRIMARY);
                    } else {
                        setBackground(
                            row % 2 == 0 ? Color.WHITE : ROW_ALT
                        );
                        setForeground(TEXT);
                    }

                    if (column == 0) {
                        setForeground(isSelected ? PRIMARY : new Color(82, 99, 122));
                    }

                    return this;
                }
            };

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
        }

        table.getColumnModel().getColumn(0).setPreferredWidth(160);
        table.getColumnModel().getColumn(1).setPreferredWidth(390);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(150);

        table.getColumnModel().getColumn(2).setCellRenderer(
            centeredRenderer()
        );

        table.getColumnModel().getColumn(3).setCellRenderer(
            centeredRenderer()
        );
    }

    private DefaultTableCellRenderer centeredRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column
            ) {
                super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column
                );

                setHorizontalAlignment(SwingConstants.CENTER);
                setFont(new Font("Segoe UI", Font.PLAIN, 13));
                setBorder(new EmptyBorder(0, 8, 0, 8));

                if (isSelected) {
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

        JLabel title = new JLabel("Kelola Data Siswa");
        title.setFont(new Font("Segoe UI", Font.BOLD, 25));
        title.setForeground(new Color(30, 55, 92));

        JLabel description = new JLabel(
            "Tambah, ubah, hapus, dan cari data induk siswa SMP pada aplikasi SIEJA."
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
        tableCard.setBackground(SURFACE);
        tableCard.setBorder(new LineBorder(BORDER, 1, true));

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        scroll.getHorizontalScrollBar().setUnitIncrement(14);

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
        addButton.addActionListener(e -> addStudent());

        editButton.setEnabled(false);
        deleteButton.setEnabled(false);

        actions.add(addButton);
        actions.add(editButton);
        actions.add(deleteButton);
        actions.add(reloadButton);

        HintTextField search = new HintTextField(
            "Cari NIS, nama, atau kelas..."
        );
        search.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        search.setForeground(TEXT);
        search.setPreferredSize(new Dimension(200, 36));
        search.setMinimumSize(new Dimension(100, 36));
        search.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(BORDER, 1, true),
            new EmptyBorder(0, 12, 0, 12)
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

        JPanel searchWrapper = new JPanel(new BorderLayout(7, 0));
        searchWrapper.setOpaque(false);

        classFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        classFilter.setBackground(Color.WHITE);
        classFilter.setPreferredSize(new Dimension(145, 36));
        classFilter.setMinimumSize(new Dimension(105, 36));

        searchWrapper.add(classFilter, BorderLayout.WEST);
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

                    classFilter.setPreferredSize(new Dimension(125, 34));
                    search.setPreferredSize(new Dimension(160, 34));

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

                    classFilter.setPreferredSize(new Dimension(145, 36));
                    search.setPreferredSize(new Dimension(200, 35));

                    toolbar.add(actions);
                    toolbar.add(searchWrapper);

                } else {
                    toolbar.setLayout(new BorderLayout(12, 0));
                    actions.setLayout(new FlowLayout(
                        FlowLayout.LEFT, 6, 0
                    ));

                    addButton.setPreferredSize(new Dimension(105, 39));
                    editButton.setPreferredSize(new Dimension(88, 39));
                    deleteButton.setPreferredSize(new Dimension(88, 39));
                    reloadButton.setPreferredSize(new Dimension(112, 39));

                    classFilter.setPreferredSize(new Dimension(165, 39));
                    search.setPreferredSize(new Dimension(275, 39));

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
        JPanel footer = new JPanel(new BorderLayout(0, 6));
        footer.setOpaque(false);

        JPanel status = new JPanel(new BorderLayout());
        status.setOpaque(false);
        status.setBorder(new EmptyBorder(2, 1, 0, 0));

        countLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        countLabel.setForeground(MUTED);

        JLabel instruction = new JLabel(
            "Pilih salah satu baris untuk mengubah atau menghapus data."
        );
        instruction.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        instruction.setForeground(MUTED);
        instruction.setHorizontalAlignment(SwingConstants.RIGHT);

        status.add(countLabel, BorderLayout.WEST);
        status.add(instruction, BorderLayout.EAST);

        footer.add(pager, BorderLayout.NORTH);
        footer.add(status, BorderLayout.SOUTH);

        return footer;
    }
    private JButton createButton(String text, boolean primary) {
        JButton button = new JButton(text);

        button.setUI(new BasicButtonUI());
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setPreferredSize(new Dimension(
            76, 36
        ));
        button.setFocusPainted(false);
        button.setBorderPainted(true);
        button.setContentAreaFilled(true);
        button.setOpaque(true);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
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

        editButton.addActionListener(e -> editStudent());
        deleteButton.addActionListener(e -> deleteStudent());
    }

    private void addStudent() {
        if (classOptions.isEmpty()) {
            showMessage("Data kelas belum tersedia. Pastikan Application Tier aktif, lalu coba lagi.");
            loadReferenceClasses();
            return;
        }

        JTextField nisn = new JTextField();
        JTextField name = new JTextField();
        JComboBox<String> gender = new JComboBox<>(new String[]{"L", "P"});
        JComboBox<ClassOption> className = createClassCombo(null);
        JPanel form = createForm(nisn, name, gender, className);

        int result = JOptionPane.showConfirmDialog(this, form, "Tambah Data Siswa",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        String newNisn = nisn.getText().trim();
        String newName = name.getText().trim();
        ClassOption selectedClass = (ClassOption) className.getSelectedItem();
        String validation = validateStudent(newNisn, newName, selectedClass);
        if (validation != null) { showMessage(validation); return; }

        Map<String, Object> payload = studentPayload(newNisn, newName,
            (String) gender.getSelectedItem(), selectedClass.id);
        setBusy(true);
        ApiWorker.execute(() -> SiejaApi.getInstance().siswa.create(payload),
            data -> { showMessage("Data siswa berhasil ditambahkan."); loadStudents(); },
            error -> showError("Gagal menambahkan siswa", error),
            () -> setBusy(false));
    }

    private void editStudent() {
        int selected = table.getSelectedRow();
        if (selected < 0) return;
        int row = table.convertRowIndexToModel(selected);
        if (row >= rowIds.size()) return;
        if (classOptions.isEmpty()) {
            showMessage("Data kelas belum tersedia. Pastikan Application Tier aktif, lalu coba lagi.");
            loadReferenceClasses();
            return;
        }

        JTextField nisn = new JTextField(String.valueOf(model.getValueAt(row, 0)));
        JTextField name = new JTextField(String.valueOf(model.getValueAt(row, 1)));
        JComboBox<String> gender = new JComboBox<>(new String[]{"L", "P"});
        gender.setSelectedItem(model.getValueAt(row, 2));
        Long currentClassId = findClassId(String.valueOf(model.getValueAt(row, 3)));
        JComboBox<ClassOption> className = createClassCombo(currentClassId);
        JPanel form = createForm(nisn, name, gender, className);

        int result = JOptionPane.showConfirmDialog(this, form, "Ubah Data Siswa",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        String newNisn = nisn.getText().trim();
        String newName = name.getText().trim();
        ClassOption selectedClass = (ClassOption) className.getSelectedItem();
        String validation = validateStudent(newNisn, newName, selectedClass);
        if (validation != null) { showMessage(validation); return; }

        long id = rowIds.get(row);
        Map<String, Object> payload = studentPayload(newNisn, newName,
            (String) gender.getSelectedItem(), selectedClass.id);
        setBusy(true);
        ApiWorker.execute(() -> SiejaApi.getInstance().siswa.update(id, payload),
            data -> { showMessage("Data siswa berhasil diperbarui."); loadStudents(); },
            error -> showError("Gagal memperbarui siswa", error),
            () -> setBusy(false));
    }

    private void deleteStudent() {
        int selected = table.getSelectedRow();
        if (selected < 0) return;
        int row = table.convertRowIndexToModel(selected);
        if (row >= rowIds.size()) return;

        int confirm = JOptionPane.showConfirmDialog(this,
            "Yakin ingin menghapus data siswa yang dipilih?",
            "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        long id = rowIds.get(row);
        setBusy(true);
        ApiWorker.execute(() -> SiejaApi.getInstance().siswa.delete(id),
            data -> { showMessage("Data siswa berhasil dihapus."); loadStudents(); },
            error -> showError("Gagal menghapus siswa", error),
            () -> setBusy(false));
    }

    private JPanel createForm(JTextField nisn, JTextField name,
            JComboBox<String> gender, JComboBox<ClassOption> className) {
        JPanel form = new JPanel(new GridLayout(0, 2, 12, 12));
        form.setBorder(new EmptyBorder(12, 8, 12, 8));
        form.setPreferredSize(new Dimension(390, 155));
        form.setBackground(Color.WHITE);
        form.add(new JLabel("NISN (10 digit)")); form.add(nisn);
        form.add(new JLabel("Nama Siswa")); form.add(name);
        form.add(new JLabel("Jenis Kelamin")); form.add(gender);
        form.add(new JLabel("Kelas")); form.add(className);
        return form;
    }

    private JComboBox<ClassOption> createClassCombo(Long selectedId) {
        JComboBox<ClassOption> combo = new JComboBox<>();
        for (ClassOption option : classOptions) combo.addItem(option);
        if (selectedId != null) {
            for (int i = 0; i < combo.getItemCount(); i++) {
                if (combo.getItemAt(i).id == selectedId) { combo.setSelectedIndex(i); break; }
            }
        }
        return combo;
    }

    private Long findClassId(String label) {
        for (ClassOption option : classOptions) if (option.toString().equals(label)) return option.id;
        return null;
    }

    private Map<String, Object> studentPayload(String nisn, String nama, String gender, long idKelas) {
        Map<String, Object> data = new HashMap<>();
        data.put("nisn", nisn);
        data.put("nama", nama);
        data.put("jenis_kelamin", gender);
        data.put("id_kelas", idKelas);
        return data;
    }

    private String validateStudent(String nisn, String nama, ClassOption kelas) {
        if (nisn.isBlank() || nama.isBlank() || kelas == null) return "NISN, nama siswa, dan kelas wajib diisi.";
        if (!nisn.matches("[0-9]{10}")) return "NISN wajib terdiri dari tepat 10 digit angka.";
        if (nama.length() > 100) return "Nama siswa maksimal 100 karakter.";
        return null;
    }

    private void loadReferenceClasses() {
        ApiWorker.execute(() -> SiejaApi.getInstance().kelas.getAll(), data -> {
            classOptions.clear();
            if (data != null && data.isJsonArray()) {
                for (JsonElement item : data.getAsJsonArray()) {
                    if (!item.isJsonObject()) continue;
                    JsonObject obj = item.getAsJsonObject();
                    long id = obj.has("id_kelas") && !obj.get("id_kelas").isJsonNull() ? obj.get("id_kelas").getAsLong() : -1;
                    if (id < 1) continue;
                    String nama = jsonString(obj, "nama", "Kelas");
                    String tingkat = jsonString(obj, "tingkat", "");
                    classOptions.add(new ClassOption(id, tingkat.isBlank() ? nama : tingkat + " - " + nama));
                }
            }

            updatingClassFilter = true;
            try {
                classFilter.removeAllItems();
                classFilter.addItem(new ClassOption(0, "Semua Kelas"));

                for (ClassOption option : classOptions) {
                    classFilter.addItem(option);
                }

                int selectedIndex = 0;

                if (selectedClassFilterId != null) {
                    boolean found = false;

                    for (int i = 1; i < classFilter.getItemCount(); i++) {
                        if (classFilter.getItemAt(i).id == selectedClassFilterId) {
                            selectedIndex = i;
                            found = true;
                            break;
                        }
                    }

                    if (!found) {
                        selectedClassFilterId = null;
                    }
                }

                classFilter.setSelectedIndex(selectedIndex);
            } finally {
                updatingClassFilter = false;
            }
        }, error -> showError("Gagal memuat referensi kelas", error), null);
    }

    private void loadStudents() {
        if (loading) {
            reloadPending = true;
            return;
        }

        loading = true;
        reloadPending = false;
        setBusy(true);

        final int requestedPage = page;
        final String keyword = searchText;
        final Long filterKelasId = selectedClassFilterId;

        ApiWorker.execute(
            () -> {
                Map<String, Object> filters = new HashMap<>();

                if (filterKelasId != null) {
                    filters.put("id_kelas", filterKelasId);
                }

                return SiejaApi.getInstance().siswa.getPage(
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
                rowIds.clear();

                JsonArray items = result.has("items") && result.get("items").isJsonArray()
                    ? result.getAsJsonArray("items") : new JsonArray();

                for (JsonElement item : items) {
                    if (!item.isJsonObject()) continue;
                    JsonObject obj = item.getAsJsonObject();
                    long id = obj.has("id_siswa") && !obj.get("id_siswa").isJsonNull() ? obj.get("id_siswa").getAsLong() : -1;
                    if (id < 1) continue;
                    rowIds.add(id);
                    model.addRow(new Object[]{jsonString(obj, "nisn", ""), jsonString(obj, "nama", ""),
                        jsonString(obj, "jenis_kelamin", ""), jsonString(obj, "nama_kelas", "")});
                }

                updateCount();
            },
            error -> showError("Gagal memuat data siswa", error),
            () -> {
                loading = false;
                setBusy(false);

                if (reloadPending) {
                    loadStudents();
                }
            }
        );
    }

    private static String jsonString(JsonObject obj, String key, String fallback) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsString() : fallback;
    }

    private void setBusy(boolean busy) {
        editButton.setEnabled(!busy && table.getSelectedRow() >= 0);
        deleteButton.setEnabled(!busy && table.getSelectedRow() >= 0);
        table.setEnabled(!busy);
        reloadButton.setEnabled(!busy);
        pager.setBusy(busy);
    }

    private void showError(String title, Throwable error) {
        String message = error == null || error.getMessage() == null ? "Terjadi kesalahan tidak diketahui." : error.getMessage();
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private static final class ClassOption {
        final long id;
        final String label;
        ClassOption(long id, String label) { this.id = id; this.label = label; }
        @Override public String toString() { return label; }
    }

    private void updateCount() {
        pager.update(page, totalPages);

        String total = String.format("%,d", totalData).replace(',', '.');
        String suffix = searchText.isEmpty() ? "" : " (hasil pencarian)";

        if (selectedClassFilterId != null) {
            suffix += " (filter kelas aktif)";
        }

        int start = totalData == 0 ? 0 : ((page - 1) * PAGE_SIZE) + 1;
        int end = Math.min(start + model.getRowCount() - 1, totalData);

        String rentang = totalData == 0
            ? "0"
            : String.format("%,d-%s", start, String.format("%,d", end))
                .replace(',', '.');

        countLabel.setText(
            "Menampilkan " + rentang + " dari " + total
                + " data siswa" + suffix
        );
    }


    private void showMessage(String message) {
        JOptionPane.showMessageDialog(
            this,
            message,
            "Informasi Data Siswa",
            JOptionPane.INFORMATION_MESSAGE
        );
    }

    private static class HintTextField extends JTextField {
        private final String hint;

        HintTextField(String hint) {
            this.hint = hint;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);

            if (getText().isEmpty() && !isFocusOwner()) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON
                );

                Insets insets = getInsets();
                g.setColor(new Color(158, 168, 183));
                g.setFont(getFont());

                g.drawString(
                    hint,
                    insets.left,
                    getHeight() / 2 + g.getFontMetrics().getAscent() / 2 - 2
                );

                g.dispose();
            }
        }
    }
}
