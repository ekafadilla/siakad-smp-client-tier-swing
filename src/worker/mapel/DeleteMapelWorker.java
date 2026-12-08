package worker.mapel;
import controller.MapelController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class DeleteMapelWorker {
    private final MapelController controller;
    public DeleteMapelWorker(MapelController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(long id, Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.delete(id), success, error);
    }
}
