package api;

public final class SiejaApi {
    private static final SiejaApi INSTANCE = new SiejaApi();
    public final ApiClient client = new ApiClient();
    public final NilaiSiswaApiClient nilaiSiswa = new NilaiSiswaApiClient(client);
    public final LaporanApiClient laporan = new LaporanApiClient(client);
    public final SiswaApiClient siswa = new SiswaApiClient(client);
    public final GuruApiClient guru = new GuruApiClient(client);
    public final KelasApiClient kelas = new KelasApiClient(client);
    public final MapelApiClient mapel = new MapelApiClient(client);

    private SiejaApi() {
    }

    public static SiejaApi getInstance() {
        return INSTANCE;
    }
}
