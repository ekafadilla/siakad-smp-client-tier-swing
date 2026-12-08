package view.modul.laporan.nilai;

import view.components.ModulePagePanel;

public class LaporanNilaiPanel extends ModulePagePanel {
    public LaporanNilaiPanel() {
        super(
            "Cetak Nilai per Siswa",
            "Menyiapkan laporan nilai berdasarkan kelas dan mapel.",
            new String[]{"Siswa","Mata Pelajaran","Tugas","UTS","UAS","Nilai Akhir"},
            true,
            null,
            null,
            new String[]{"nama_siswa","nama_mapel","nilai_tugas","nilai_uts","nilai_uas","nilai_akhir"},
            "nilai"
        );
    }
}
