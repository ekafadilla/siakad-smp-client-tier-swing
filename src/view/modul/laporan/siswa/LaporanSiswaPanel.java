package view.modul.laporan.siswa;

import view.components.ModulePagePanel;

public class LaporanSiswaPanel extends ModulePagePanel {
    public LaporanSiswaPanel() {
        super(
            "Cetak Daftar Siswa",
            "Menyiapkan laporan daftar siswa dengan filter kelas.",
            new String[]{"NISN", "Nama Siswa", "Nama Kelas"},
            true,
            "/api/siswa",
            "id_siswa",
            new String[]{"nisn", "nama", "nama_kelas"},
            null,
            null,
            true
        );
    }
}
