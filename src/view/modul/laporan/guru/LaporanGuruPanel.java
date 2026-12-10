package view.modul.laporan.guru;

import view.components.ModulePagePanel;

public class LaporanGuruPanel extends ModulePagePanel {
    public LaporanGuruPanel() {
        super(
            "Cetak Daftar Guru",
            "Menyiapkan laporan daftar guru.",
            new String[]{"NIP", "Nama Guru", "Jenis Kelamin"},
            true,
            "/api/guru",
            "id_guru",
            new String[]{"nip", "nama", "jenis_kelamin"},
            null,
            null,
            true
        );
    }
}