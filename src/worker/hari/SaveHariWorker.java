package worker.hari;
import controller.HariController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class SaveHariWorker {
    private final HariController controller;
    public SaveHariWorker(HariController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(java.util.Map<String,Object> data, Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.create(data), success, error);
    }
}
