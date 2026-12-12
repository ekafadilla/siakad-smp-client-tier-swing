package view.modul.laporan.nilai;

import view.components.ModulePagePanel;

public class LaporanNilaiPanel extends ModulePagePanel {
    public LaporanNilaiPanel() {
        super(
            "Cetak Nilai per Siswa",
            "Pilih siswa untuk melihat seluruh nilai dari semua mata pelajaran.",
            new String[]{"Nama Siswa", "Kelas"},
            true,
            null,
            null,
            new String[]{"nama_siswa","nama_kelas"},
            null,
            "nilai",
            true
        );
    }
}

