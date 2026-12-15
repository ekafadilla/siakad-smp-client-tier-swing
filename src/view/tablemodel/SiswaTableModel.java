package view.tablemodel;
public final class SiswaTableModel extends JsonTableModel {
    public SiswaTableModel() {
        super(new String[]{"ID", "NISN", "Nama", "Jenis Kelamin", "Kelas"},
              new String[]{"id_siswa", "nisn", "nama", "jenis_kelamin", "nama_kelas"});
    }
    
}
