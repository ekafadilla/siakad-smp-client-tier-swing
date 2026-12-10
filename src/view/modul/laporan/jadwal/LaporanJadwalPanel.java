package view.modul.laporan.jadwal;

import view.components.ModulePagePanel;

public class LaporanJadwalPanel extends ModulePagePanel {
    public LaporanJadwalPanel() {
        super(
            "Cetak Jadwal per Kelas",
            "Menyiapkan laporan jadwal berdasarkan kelas.",
            new String[]{
                "Hari",
                "Mulai",
                "Selesai",
                "Mata Pelajaran",
                "Guru"
            },
            true,
            null,
            null,
            new String[]{
                "nama_hari",
                "waktu_mulai",
                "waktu_selesai",
                "nama_mapel",
                "nama_guru"
            },
            null,
            "jadwal",
            true
        );
    }
}