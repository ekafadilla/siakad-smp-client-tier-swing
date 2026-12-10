package view.modul.akademik.nilai;

import view.components.ModulePagePanel;

public class KelolaNilaiPanel extends ModulePagePanel {
    public KelolaNilaiPanel() {
        super(
            "Kelola Nilai Siswa",
            "Mengelola nilai siswa berdasarkan kelas dan mata pelajaran.",
            new String[]{
                "Nama Siswa",
                "Mata Pelajaran",
                "Tugas",
                "UTS",
                "UAS",
                "Nilai Akhir"
            },
            false,
            "/api/nilai-siswa",
            "id_nilai",
            new String[]{
                "nama_siswa",
                "nama_mapel",
                "nilai_tugas",
                "nilai_uts",
                "nilai_uas",
                "nilai_akhir"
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