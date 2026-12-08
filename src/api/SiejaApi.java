package api;

public final class SiejaApi {
    private static final SiejaApi INSTANCE = new SiejaApi();
    public final ApiClient client = new ApiClient();
    public final NilaiSiswaApiClient nilaiSiswa = new NilaiSiswaApiClient(client);
    public final LaporanApiClient laporan = new LaporanApiClient(client);

    private SiejaApi() {
    }

    public static SiejaApi getInstance() {
        return INSTANCE;
    }
}
