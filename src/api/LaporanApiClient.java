package api;
import com.google.gson.JsonElement;
import java.util.LinkedHashMap;
import java.util.Map;

public final class LaporanApiClient {
    private final ApiClient api;
    public LaporanApiClient(ApiClient api) { this.api = api; }
    public JsonElement jadwalKelas(Long idKelas) {
        Map<String,Object> q = new LinkedHashMap<>();
        if (idKelas != null) q.put("id_kelas", idKelas);
        return api.get("/api/laporan/jadwal-kelas", q);
    }
    public JsonElement nilaiSiswa(Long idKelas, Long idMapel) {
        Map<String,Object> q = new LinkedHashMap<>();
        if (idKelas != null) q.put("id_kelas", idKelas);
        if (idMapel != null) q.put("id_mapel", idMapel);
        return api.get("/api/laporan/nilai-siswa", q);
    }
}
