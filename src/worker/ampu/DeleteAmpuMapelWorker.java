package worker.ampu;
import controller.AmpuMapelController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class DeleteAmpuMapelWorker {
    private final AmpuMapelController controller;
    public DeleteAmpuMapelWorker(AmpuMapelController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(long id, Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.delete(id), success, error);
    }
}
