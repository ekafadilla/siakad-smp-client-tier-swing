package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Model konfigurasi navigasi: kategori menu dan daftar submenu. */
public final class MenuItem {

    private final String judul;
    private final String keyCardLayout;
    private final String icon;
    private final List<MenuItem> listSubMenuItem = new ArrayList<>();

    public MenuItem(String judul, String keyCardLayout, String icon) {
        this.judul = Objects.requireNonNull(judul, "judul tidak boleh null");
        this.keyCardLayout = keyCardLayout;
        this.icon = icon;
    }

    public String getJudul() {
        return judul;
    }

    public String getKeyCardLayout() {
        return keyCardLayout;
    }

    public String getIcon() {
        return icon;
    }

    public List<MenuItem> getListSubMenuItem() {
        return Collections.unmodifiableList(listSubMenuItem);
    }

    public boolean hasSubMenuItem() {
        return !listSubMenuItem.isEmpty();
    }

    public void addSubMenuItem(MenuItem subMenuItem) {
        listSubMenuItem.add(Objects.requireNonNull(subMenuItem, "submenu tidak boleh null"));
    }
}