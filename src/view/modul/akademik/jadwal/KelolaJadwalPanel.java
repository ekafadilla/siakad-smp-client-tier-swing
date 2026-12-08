package view.modul.akademik.jadwal;

import view.components.ModulePagePanel;

public class KelolaJadwalPanel extends ModulePagePanel {
    public KelolaJadwalPanel() {
        super(
            "Kelola Jadwal",
            "Mengatur jadwal berdasarkan kelas, guru, dan hari.",
            new String[]{"ID Hari","Jam Mulai","Jam Selesai","ID Kelas","ID Ampu"},
            false,
            "/api/jadwal",
            "id_jadwal",
            new String[]{"id_hari","waktu_mulai","waktu_selesai","id_kelas","id_ampu"},
            null
        );
    }
}
