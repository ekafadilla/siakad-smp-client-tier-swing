package view.modul.akademik.ampu;

import view.components.ModulePagePanel;

public class AmpuMataPelajaranPanel extends ModulePagePanel {
    public AmpuMataPelajaranPanel() {
        super(
            "Ampu Mata Pelajaran",
            "Mengatur penugasan guru untuk mata pelajaran dan kelas.",
            new String[]{"ID Guru","ID Mata Pelajaran"},
            false,
            "/api/ampu-mapel",
            "id_ampu",
            new String[]{"id_guru","id_mapel"},
            null
        );
    }
}
