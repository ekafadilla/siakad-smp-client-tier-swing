package view.tablemodel;
public final class GuruTableModel extends JsonTableModel {
    public GuruTableModel() {
        super(new String[]{"ID", "NIP", "Nama", "Jenis Kelamin"},
              new String[]{"id_guru", "nip", "nama", "jenis_kelamin"});
    }
}
