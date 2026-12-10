package view.modul.akademik.kelas;

import view.components.ModulePagePanel;

public class KelolaKelasPanel extends ModulePagePanel {
    public KelolaKelasPanel() {
        super(
            "Kelola Kelas",
            "Mengelola rombongan belajar dan wali kelas.",
            new String[]{"Nama Kelas", "Tingkat", "Wali Kelas"},
            false,
            "/api/kelas",
            "id_kelas",
            new String[]{"nama", "tingkat", "nama_wali_kelas"},
            new String[]{"nama", "tingkat", "wali_kelas"},
            null,
            true
        );
    }
}