package worker.ampu;
import controller.AmpuMapelController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class LoadAmpuMapelWorker {
    private final AmpuMapelController controller;
    public LoadAmpuMapelWorker(AmpuMapelController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.getAll(), success, error);
    }
}
