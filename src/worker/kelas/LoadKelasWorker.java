package worker.kelas;
import controller.KelasController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class LoadKelasWorker {
    private final KelasController controller;
    public LoadKelasWorker(KelasController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.getAll(), success, error);
    }
}
