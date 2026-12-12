package view.modul.akademik.nilai;

import view.components.ModulePagePanel;

public class KelolaNilaiPanel extends ModulePagePanel {
    public KelolaNilaiPanel() {
        super(
            "Kelola Nilai Siswa",
            "Mengelola nilai siswa berdasarkan kelas dan mata pelajaran.",
            new String[]{
                "Nama Siswa",
                "Kelas"
            },
            false,
            "/api/nilai-siswa",
            "id_nilai",
            new String[]{
                "nama",
                "nama_kelas"
            },
            new String[]{
                "id_siswa",
                "id_mapel",
                "nilai_tugas",
                "nilai_uts",
                "nilai_uas"
            },
            null,
            true
        );
    }
}