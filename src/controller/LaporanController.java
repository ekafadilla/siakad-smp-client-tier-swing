package controller;
import api.LaporanApiClient;
import com.google.gson.JsonElement;
public final class LaporanController {
    private final LaporanApiClient api;
    public LaporanController(LaporanApiClient api) { this.api = api; }
    public JsonElement jadwalKelas(Long idKelas) { return api.jadwalKelas(idKelas); }
    public JsonElement nilaiSiswa(Long idKelas, Long idMapel) { return api.nilaiSiswa(idKelas,idMapel); }
}
