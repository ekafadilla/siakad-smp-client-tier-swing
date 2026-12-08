package worker.hari;
import controller.HariController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class UpdateHariWorker {
    private final HariController controller;
    public UpdateHariWorker(HariController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(long id, java.util.Map<String,Object> data, Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.update(id, data), success, error);
    }
}
