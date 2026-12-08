package view.modul.laporan.siswa;

import view.components.ModulePagePanel;

public class LaporanSiswaPanel extends ModulePagePanel {
    public LaporanSiswaPanel() {
        super(
            "Cetak Daftar Siswa",
            "Menyiapkan laporan daftar siswa dengan filter kelas.",
            new String[]{"NISN","Nama Siswa","ID Kelas"},
            true,
            "/api/siswa",
            "id_siswa",
            new String[]{"nisn","nama","id_kelas"},
            null
        );
    }
}
