package worker.jadwal;
import controller.JadwalController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class SaveJadwalWorker {
    private final JadwalController controller;
    public SaveJadwalWorker(JadwalController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(java.util.Map<String,Object> data, Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.create(data), success, error);
    }
}
