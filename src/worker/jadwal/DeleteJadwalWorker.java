package worker.jadwal;
import controller.JadwalController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class DeleteJadwalWorker {
    private final JadwalController controller;
    public DeleteJadwalWorker(JadwalController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(long id, Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.delete(id), success, error);
    }
}
