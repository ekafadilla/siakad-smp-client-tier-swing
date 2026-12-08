package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import view.modul.dashboard.DashboardPanel;
import view.components.ModulePagePanel;
import view.modul.siswa.KelolaSiswaPanel;
import view.modul.guru.KelolaGuruPanel;
import view.modul.akademik.jadwal.KelolaJadwalPanel;
import view.modul.akademik.kelas.KelolaKelasPanel;
import view.modul.akademik.mapel.KelolaMapelPanel;
import view.modul.akademik.ampu.AmpuMataPelajaranPanel;
import view.modul.akademik.nilai.KelolaNilaiPanel;
import view.modul.laporan.siswa.LaporanSiswaPanel;
import view.modul.laporan.guru.LaporanGuruPanel;
import view.modul.laporan.jadwal.LaporanJadwalPanel;
import view.modul.laporan.nilai.LaporanNilaiPanel;
import view.menu.HamburgerButton;
import view.menu.PanelMenu;

public class FrameUtama extends JFrame {

    private static final int COMPACT_MAX = 576;
    private static final int SPLIT_MAX = 768;
    private static final int INTERMEDIATE_MAX = 992;
    private static final int DESKTOP_SMALL_MAX = 1200;
    private static final int DESKTOP_STANDARD_MAX = 1400;
    

    private static final Color TEXT =
        new Color(55, 65, 80);

    private static final Color MUTED =
        new Color(105, 115, 130);

    private static final Color BORDER =
        new Color(215, 221, 228);

    private final CardLayout cardLayout = new CardLayout();

    private final JPanel contentPanel =
        new JPanel(cardLayout);

    private final JPanel root =
        new JPanel(new BorderLayout());

    private final JPanel rightPanel =
        new JPanel(new BorderLayout());

    private final PanelMenu sidebar;

    private final HamburgerButton hamburgerButton =
        new HamburgerButton();

    private final JLabel breadcrumb =
        new JLabel();

    private final JLabel information =
        new JLabel("Sistem Informasi Akademik  \u2022  Admin");

    private final Map<String, PageDefinition> pages =
        new LinkedHashMap<>();

    private boolean drawerOpen = false;
    private boolean sidebarInLayout = true;
    private boolean compactMode = false;

    public FrameUtama() {

        setTitle("SIEJA - Sistem Informasi Akademik");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setSize(1366, 900);
        setMinimumSize(new Dimension(520, 480));
        setLocationRelativeTo(null);

        registerPages();

        sidebar = new PanelMenu(this::showPage);

        root.setBackground(Color.WHITE);
        contentPanel.setBackground(Color.WHITE);
        rightPanel.setBackground(Color.WHITE);

        // Dashboard
        contentPanel.add(
            wrapPage(new DashboardPanel()),
            "dashboard"
        );

        // Semua halaman modul
        addModulePages();

        // Header dan konten utama
        rightPanel.add(createHeader(), BorderLayout.NORTH);
        rightPanel.add(contentPanel, BorderLayout.CENTER);

        // Susunan desktop awal
        root.add(sidebar, BorderLayout.WEST);
        root.add(rightPanel, BorderLayout.CENTER);

        setContentPane(root);

        // Event tombol hamburger
        hamburgerButton.addActionListener(e -> {
            drawerOpen = !drawerOpen;
            applyResponsiveLayout();
        });

        // Mendeteksi perubahan ukuran jendela
        addComponentListener(new ComponentAdapter() {

            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveLayout();
            }
        });

        showPage("dashboard");

        SwingUtilities.invokeLater(() -> {
            applyResponsiveLayout();

            SwingUtilities.invokeLater(() -> {
                sidebar.debugFooterSize();
            });
        });
    }

    private void applyResponsiveLayout() {

        // Mengambil lebar aktual frame aplikasi
        int width = getWidth();

        if (width <= 0) {
            width = 1366;
        }

        // Menentukan kategori responsif sesuai PPT 10
        String category;

        if (width <= COMPACT_MAX) {
            category = "COMPACT";
        } else if (width <= SPLIT_MAX) {
            category = "SPLIT";
        } else if (width <= INTERMEDIATE_MAX) {
            category = "INTERMEDIATE";
        } else if (width <= DESKTOP_SMALL_MAX) {
            category = "DESKTOP_SMALL";
        } else if (width < DESKTOP_STANDARD_MAX) {
            category = "DESKTOP_STANDARD";
        } else {
            category = "DESKTOP_LARGE";
        }

        // Compact dan Split menggunakan hamburger drawer
        boolean useDrawer = width <= SPLIT_MAX;

        // Intermediate menggunakan sidebar ringkas
        boolean condensedSidebar =
            width <= INTERMEDIATE_MAX;

        // Sidebar ditampilkan jika mode desktop
        // atau drawer sedang dibuka
        boolean shouldShowSidebar =
            !useDrawer || drawerOpen;

        // Atur ukuran sidebar
        sidebar.setCompactMode(condensedSidebar);

        // Atur tombol hamburger
        hamburgerButton.setVisible(useDrawer);

        // Informasi header menyesuaikan ruang
        information.setVisible(width > 560);

        // Perbarui susunan sidebar hanya ketika diperlukan
        if (compactMode != useDrawer
                || sidebarInLayout != shouldShowSidebar) {

            compactMode = useDrawer;
            sidebarInLayout = shouldShowSidebar;

            if (shouldShowSidebar) {

                if (sidebar.getParent() != root) {
                    root.add(sidebar, BorderLayout.WEST);
                }

                sidebar.setPreferredSize(
                    new Dimension(230, 0)
                );

            } else {

                root.remove(sidebar);
            }

            root.revalidate();
            root.repaint();
        }

        // Saat kembali ke desktop, tutup status drawer
        if (!useDrawer) {
            drawerOpen = false;
        }

        // Simpan kategori terakhir untuk pemeriksaan
        setName(category);
    }
    private JPanel createHeader() {

        JPanel header = new JPanel(new BorderLayout());

        header.setBackground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 55));

        header.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(
                    0, 0, 1, 0, BORDER
                ),
                new EmptyBorder(0, 12, 0, 15)
            )
        );

        JPanel left = new JPanel(
            new FlowLayout(FlowLayout.LEFT, 10, 0)
        );

        left.setOpaque(false);

        breadcrumb.setFont(
            new Font("Segoe UI", Font.PLAIN, 12)
        );

        breadcrumb.setForeground(TEXT);

        information.setFont(
            new Font("Segoe UI", Font.PLAIN, 12)
        );

        information.setForeground(MUTED);
        information.setHorizontalAlignment(
            SwingConstants.RIGHT
        );

        left.add(hamburgerButton);
        left.add(breadcrumb);

        header.add(left, BorderLayout.WEST);
        header.add(information, BorderLayout.EAST);

        return header;
    }

    private void registerPages() {

        pages.put("siswa",
            new PageDefinition(
                "Kelola Data Siswa",
                "Mengelola identitas siswa dan penempatan kelas.",
                new String[]{
                    "NISN", "Nama Siswa", "Kelas",
                    "Jenis Kelamin", "Alamat"
                }, false
            )
        );

        pages.put("guru",
            new PageDefinition(
                "Kelola Data Guru",
                "Mengelola data pendidik dan informasi guru.",
                new String[]{
                    "NIP", "Nama Guru",
                    "Mata Pelajaran", "No. HP"
                }, false
            )
        );

        pages.put("jadwal",
            new PageDefinition(
                "Kelola Jadwal",
                "Mengatur jadwal berdasarkan kelas, guru, dan hari.",
                new String[]{
                    "Hari", "Jam", "Kelas",
                    "Mata Pelajaran", "Guru"
                }, false
            )
        );

        pages.put("kelas",
            new PageDefinition(
                "Kelola Kelas",
                "Mengelola rombongan belajar dan wali kelas.",
                new String[]{
                    "Nama Kelas", "Tingkat", "Wali Kelas"
                }, false
            )
        );

        pages.put("mapel",
            new PageDefinition(
                "Kelola Mapel",
                "Mengelola daftar mata pelajaran dan ketentuan nilai.",
                new String[]{
                    "Kode Mapel", "Nama Mata Pelajaran", "KKM"
                }, false
            )
        );

        pages.put("ampu",
            new PageDefinition(
                "Ampu Mata Pelajaran",
                "Mengatur penugasan guru untuk mata pelajaran dan kelas.",
                new String[]{
                    "Guru", "Mata Pelajaran", "Kelas"
                }, false
            )
        );

        pages.put("nilai",
            new PageDefinition(
                "Kelola Nilai Siswa",
                "Mengelola nilai siswa berdasarkan kelas dan mapel.",
                new String[]{
                    "Siswa", "Mata Pelajaran", "Tugas",
                    "UTS", "UAS", "Nilai Akhir"
                }, false
            )
        );

        pages.put("laporan_siswa",
            new PageDefinition(
                "Cetak Daftar Siswa",
                "Menyiapkan laporan daftar siswa dengan filter kelas.",
                new String[]{
                    "NISN", "Nama Siswa", "Kelas"
                }, true
            )
        );

        pages.put("laporan_guru",
            new PageDefinition(
                "Cetak Daftar Guru",
                "Menyiapkan laporan daftar guru.",
                new String[]{
                    "NIP", "Nama Guru", "Mata Pelajaran"
                }, true
            )
        );

        pages.put("laporan_jadwal",
            new PageDefinition(
                "Cetak Jadwal per Kelas",
                "Menyiapkan laporan jadwal berdasarkan kelas.",
                new String[]{
                    "Hari", "Jam", "Mata Pelajaran", "Guru"
                }, true
            )
        );

        pages.put("laporan_nilai",
            new PageDefinition(
                "Cetak Nilai per Siswa",
                "Menyiapkan laporan nilai berdasarkan kelas dan mapel.",
                new String[]{
                    "Siswa", "Mata Pelajaran", "Tugas",
                    "UTS", "UAS", "Nilai Akhir"
                }, true
            )
        );
    }

    private void addModulePages() {

        for (Map.Entry<String, PageDefinition> entry : pages.entrySet()) {

            String key = entry.getKey();
            JPanel panel;

            switch (key) {
                case "siswa":
                    panel = new KelolaSiswaPanel();
                    break;

                case "guru":
                    panel = new KelolaGuruPanel();
                    break;

                case "jadwal":
                    panel = new KelolaJadwalPanel();
                    break;

                case "kelas":
                    panel = new KelolaKelasPanel();
                    break;

                case "mapel":
                    panel = new KelolaMapelPanel();
                    break;

                case "ampu":
                    panel = new AmpuMataPelajaranPanel();
                    break;

                case "nilai":
                    panel = new KelolaNilaiPanel();
                    break;

                case "laporan_siswa":
                    panel = new LaporanSiswaPanel();
                    break;

                case "laporan_guru":
                    panel = new LaporanGuruPanel();
                    break;

                case "laporan_jadwal":
                    panel = new LaporanJadwalPanel();
                    break;

                case "laporan_nilai":
                    panel = new LaporanNilaiPanel();
                    break;

                default:
                    PageDefinition page = entry.getValue();
                    panel = new ModulePagePanel(
                        page.title,
                        page.description,
                        page.columns,
                        page.reportMode
                    );
                    break;
            }

            contentPanel.add(panel, key);
        }
    }
    private JScrollPane wrapPage(JPanel panel) {

        JScrollPane scroll = new JScrollPane(panel);

        scroll.setBorder(null);

        scroll.setHorizontalScrollBarPolicy(
            JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED
        );

        scroll.setVerticalScrollBarPolicy(
            JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
        );

        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(Color.WHITE);

        return scroll;
    }

    private void showPage(String page) {

        String target = "dashboard";
        String pageName = "Beranda";

        if (pages.containsKey(page)) {

            target = page;
            pageName = pages.get(page).title;
        }

        cardLayout.show(contentPanel, target);

        breadcrumb.setText(
            "SIEJA   |   " + pageName
        );

        sidebar.setActiveMenu(target);

        // Setelah memilih menu, tutup drawer di layar kecil
        if (compactMode && drawerOpen) {

            drawerOpen = false;
            applyResponsiveLayout();
        }

        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private static final class PageDefinition {

        private final String title;
        private final String description;
        private final String[] columns;
        private final boolean reportMode;

        private PageDefinition(
            String title,
            String description,
            String[] columns,
            boolean reportMode
        ) {

            this.title = title;
            this.description = description;
            this.columns = columns;
            this.reportMode = reportMode;
        }
    }
}
