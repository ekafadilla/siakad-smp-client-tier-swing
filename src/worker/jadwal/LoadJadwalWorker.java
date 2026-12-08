package worker.jadwal;
import controller.JadwalController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class LoadJadwalWorker {
    private final JadwalController controller;
    public LoadJadwalWorker(JadwalController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.getAll(), success, error);
    }
}
