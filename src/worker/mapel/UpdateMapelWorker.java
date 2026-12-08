package worker.mapel;
import controller.MapelController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class UpdateMapelWorker {
    private final MapelController controller;
    public UpdateMapelWorker(MapelController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(long id, java.util.Map<String,Object> data, Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.update(id, data), success, error);
    }
}
