package worker.guru;
import controller.GuruController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class LoadGuruWorker {
    private final GuruController controller;
    public LoadGuruWorker(GuruController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.getAll(), success, error);
    }
}
