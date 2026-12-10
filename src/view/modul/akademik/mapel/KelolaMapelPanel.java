package view.modul.akademik.mapel;

import view.components.ModulePagePanel;

public class KelolaMapelPanel extends ModulePagePanel {
    public KelolaMapelPanel() {
        super(
            "Kelola Mapel",
            "Mengelola daftar mata pelajaran dan ketentuan nilai.",
            new String[]{"Nama Mata Pelajaran"},
            false,
            "/api/mapel",
            "id_mapel",
            new String[]{"nama"},
            new String[]{"nama"},
            null,
            true
        );
    }
}