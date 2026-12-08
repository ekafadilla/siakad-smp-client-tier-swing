package view.tablemodel;
public final class NilaiSiswaTableModel extends JsonTableModel {
    public NilaiSiswaTableModel() {
        super(new String[]{"ID", "Siswa", "Mapel", "Tugas", "UTS", "UAS", "Nilai Akhir"},
              new String[]{"id_nilai", "nama_siswa", "nama_mapel", "nilai_tugas", "nilai_uts", "nilai_uas", "nilai_akhir"});
    }
}
