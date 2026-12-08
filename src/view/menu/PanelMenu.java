package view.menu;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import model.MenuItem;
import view.SIEJAIcon;

public class PanelMenu extends JPanel {

    private static final Color SIDEBAR = new Color(238, 243, 255);
    private static final Color PRIMARY = new Color(13, 55, 125);
    private static final Color TEXT = new Color(45, 57, 75);
    private static final Color BORDER = new Color(205, 216, 232);

    private final Consumer<String> navigation;
    private final Map<String, PanelMenuItem> menuItems = new LinkedHashMap<>();
    private final List<SectionUI> sections = new ArrayList<>();
    private final JPanel menuBody = new JPanel();
    private final JButton brandButton = new JButton();
    private JPanel footer;
    private boolean compactMode = true;

    public PanelMenu(Consumer<String> navigation) {
        this.navigation = navigation;
        setLayout(new BorderLayout());
        setBackground(SIDEBAR);
        setPreferredSize(new Dimension(230, 700));
        setMinimumSize(new Dimension(210, 0));

        add(createBrand(), BorderLayout.NORTH);
        add(createMenuContent(), BorderLayout.CENTER);
        footer = createFooter();
        add(footer, BorderLayout.SOUTH);

        setCompactMode(false);
    }

    private Component createBrand() {
        brandButton.setLayout(new FlowLayout(FlowLayout.LEFT, 15, 0));
        brandButton.setPreferredSize(new Dimension(230, 72));
        brandButton.setMinimumSize(new Dimension(210, 58));
        brandButton.setBackground(SIDEBAR);
        brandButton.setOpaque(true);
        brandButton.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        brandButton.setFocusPainted(false);
        brandButton.setBorderPainted(true);
        brandButton.setContentAreaFilled(false);
        brandButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        brandButton.setHorizontalAlignment(SwingConstants.LEFT);
        brandButton.addActionListener(e -> navigation.accept("dashboard"));

        JLabel logo = new JLabel(new SIEJAIcon("graduation", PRIMARY, 26));

        JPanel texts = new JPanel();
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.setOpaque(false);
        texts.setAlignmentY(Component.CENTER_ALIGNMENT);

        JLabel name = new JLabel("SIEJA");
        name.setFont(new Font("Segoe UI", Font.BOLD, 19));
        name.setForeground(PRIMARY);

        JLabel description = new JLabel("Sistem Informasi Akademik");
        description.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        description.setForeground(TEXT);

        texts.add(name);
        texts.add(Box.createVerticalStrut(2));
        texts.add(description);

        brandButton.add(logo);
        brandButton.add(texts);
        return brandButton;
    }

    private JScrollPane createMenuContent() {
        menuBody.setLayout(new BoxLayout(menuBody, BoxLayout.Y_AXIS));
        menuBody.setBackground(SIDEBAR);

        addSection(menuBody, createModule("MODUL DATA MASTER", "folder",
            new MenuItem("Kelola Data Siswa", "siswa", null),
            new MenuItem("Kelola Data Guru", "guru", null)));

        addSection(menuBody, createModule("MODUL AKADEMIK", "calendar",
            new MenuItem("Kelola Jadwal", "jadwal", null),
            new MenuItem("Kelola Kelas", "kelas", null),
            new MenuItem("Kelola Mapel", "mapel", null),
            new MenuItem("Ampu Mata Pelajaran", "ampu", null)));

        addSection(menuBody, createModule("MODUL PENILAIAN", "clipboard",
            new MenuItem("Kelola Nilai Siswa", "nilai", null)));

        addSection(menuBody, createModule("MODUL LAPORAN", "printer",
            new MenuItem("Cetak Daftar Siswa", "laporan_siswa", null),
            new MenuItem("Cetak Daftar Guru", "laporan_guru", null),
            new MenuItem("Cetak Jadwal per Kelas", "laporan_jadwal", null),
            new MenuItem("Cetak Nilai per Siswa", "laporan_nilai", null)));

        JScrollPane scroll = new JScrollPane(menuBody);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        scroll.getViewport().setBackground(SIDEBAR);
        scroll.getViewport().setOpaque(true);
        return scroll;
    }

    private MenuItem createModule(String title, String icon, MenuItem... submenus) {
        MenuItem module = new MenuItem(title, null, icon);
        for (MenuItem submenu : submenus) {
            module.addSubMenuItem(submenu);
        }
        return module;
    }

    private void addSection(JPanel parent, MenuItem module) {
        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setOpaque(false);
        section.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton heading = new JButton();
        heading.setLayout(new BorderLayout(8, 0));
        heading.setBackground(SIDEBAR);
        heading.setOpaque(true);
        heading.setBorder(BorderFactory.createEmptyBorder(8, 7, 8, 7));
        heading.setFocusPainted(false);
        heading.setBorderPainted(false);
        heading.setContentAreaFilled(false);
        heading.setCursor(new Cursor(Cursor.HAND_CURSOR));
        heading.setHorizontalAlignment(SwingConstants.LEFT);

        JLabel left = new JLabel(module.getJudul(),
            new SIEJAIcon(module.getIcon(), PRIMARY, 15), SwingConstants.LEFT);
        left.setFont(new Font("Segoe UI", Font.BOLD, 10));
        left.setForeground(PRIMARY);

        JLabel arrow = new JLabel();
        arrow.setIcon(new ChevronIcon(true, PRIMARY));
        arrow.setFont(new Font("Segoe UI", Font.BOLD, 17));
        arrow.setForeground(PRIMARY);
        arrow.setHorizontalAlignment(SwingConstants.CENTER);

        heading.add(left, BorderLayout.WEST);
        heading.add(arrow, BorderLayout.EAST);

        JPanel children = new JPanel();
        children.setLayout(new BoxLayout(children, BoxLayout.Y_AXIS));
        children.setOpaque(false);
        List<PanelMenuItem> items = new ArrayList<>();

        for (MenuItem page : module.getListSubMenuItem()) {
            PanelMenuItem item = new PanelMenuItem(page.getJudul(), () -> {
                setActiveMenu(page.getKeyCardLayout());
                navigation.accept(page.getKeyCardLayout());
            });
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
            menuItems.put(page.getKeyCardLayout(), item);
            items.add(item);
            children.add(item);
        }

        SectionUI sectionUI = new SectionUI(heading, children, arrow, items);
        heading.addActionListener((ActionEvent e) -> {
            sectionUI.expanded = !sectionUI.expanded;
            children.setVisible(sectionUI.expanded);
            arrow.setIcon(new ChevronIcon(sectionUI.expanded, PRIMARY));
            section.revalidate();
            section.repaint();
        });

        section.add(heading);
        section.add(children);
        Component gap = Box.createVerticalStrut(8);
        parent.add(section);
        parent.add(gap);
        sectionUI.gap = gap;
        sections.add(sectionUI);
    }

    private JPanel createFooter() {

        JPanel footer = new JPanel(new BorderLayout());

        footer.setPreferredSize(new Dimension(230, 45));
        footer.setMinimumSize(new Dimension(210, 45));
        footer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));

        footer.setBackground(SIDEBAR);
        footer.setOpaque(true);

        footer.setBorder(
            BorderFactory.createMatteBorder(
                1, 0, 0, 0, BORDER
            )
        );

        JLabel label = new JLabel("SMPN 2 Terisi");

        label.setFont(
            new Font("Segoe UI", Font.PLAIN, 11)
        );

        label.setForeground(PRIMARY);
        label.setHorizontalAlignment(SwingConstants.LEFT);

        label.setBorder(
            BorderFactory.createEmptyBorder(0, 15, 0, 10)
        );

        footer.add(label, BorderLayout.CENTER);

        return footer;
    }

    /** Memadatkan tinggi baris menu saat tinggi frame diperkecil. */
    public void setCompactMode(boolean compact) {
        if (compactMode == compact) {
            return;
        }
        compactMode = compact;
        footer.setVisible(true);
        menuBody.setBorder(BorderFactory.createEmptyBorder(
            compact ? 7 : 15, 10, compact ? 7 : 15, 10
        ));
        brandButton.setPreferredSize(new Dimension(230, compact ? 60 : 72));

        for (SectionUI section : sections) {
            int headingHeight = compact ? 31 : 37;
            section.heading.setPreferredSize(new Dimension(210, headingHeight));
            section.heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, headingHeight));
            section.heading.setBorder(BorderFactory.createEmptyBorder(
                compact ? 5 : 8, 7, compact ? 5 : 8, 7
            ));
            for (PanelMenuItem item : section.items) {
                item.setCompactMode(compact);
            }
            section.gap.setPreferredSize(new Dimension(0, compact ? 3 : 8));
            section.gap.setMinimumSize(new Dimension(0, compact ? 3 : 8));
            section.gap.setMaximumSize(new Dimension(Integer.MAX_VALUE, compact ? 3 : 8));
        }

        revalidate();
        repaint();
    }

    public void debugFooterSize() {
        System.out.println("===== DEBUG FOOTER =====");
        System.out.println("Sidebar size   : " + getSize());
        System.out.println("Footer size    : " + footer.getSize());
        System.out.println("Footer visible : " + footer.isVisible());
        System.out.println("Footer parent  : " + footer.getParent());
        System.out.println("Footer children: " + footer.getComponentCount());

        if (footer.getComponentCount() > 0) {
            Component label = footer.getComponent(0);
            System.out.println("Label size     : " + label.getSize());
            System.out.println("Label visible  : " + label.isVisible());
        }

        System.out.println("========================");
    }
    public void setActiveMenu(String page) {
        for (Map.Entry<String, PanelMenuItem> entry : menuItems.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(page));
        }
    }

    private static final class SectionUI {
        private final JButton heading;
        private final JPanel children;
        @SuppressWarnings("unused")
        private final JLabel arrow;
        private final List<PanelMenuItem> items;
        private Component gap;
        private boolean expanded = true;

        private SectionUI(JButton heading, JPanel children, JLabel arrow,
                          List<PanelMenuItem> items) {
            this.heading = heading;
            this.children = children;
            this.arrow = arrow;
            this.items = items;
        }
    }

    private static final class ChevronIcon implements javax.swing.Icon {

        private final boolean expanded;
        private final Color color;

        ChevronIcon(boolean expanded, Color color) {
            this.expanded = expanded;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return 14;
        }

        @Override
        public int getIconHeight() {
            return 14;
        }

        @Override
        public void paintIcon(
            java.awt.Component component,
            java.awt.Graphics graphics,
            int x,
            int y
        ) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) graphics.create();

            try {
                g2.setColor(color);
                g2.setStroke(new java.awt.BasicStroke(
                    1.8f,
                    java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND
                ));

                int cx = x + 7;
                int cy = y + 7;

                if (expanded) {
                    // Panah mengarah ke bawah
                    g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                    g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                } else {
                    // Panah mengarah ke kanan
                    g2.drawLine(cx - 2, cy - 4, cx + 2, cy);
                    g2.drawLine(cx + 2, cy, cx - 2, cy + 4);
                }
            } finally {
                g2.dispose();
            }
        }
    }
}