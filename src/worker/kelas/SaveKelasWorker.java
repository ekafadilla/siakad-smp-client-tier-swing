package worker.kelas;
import controller.KelasController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class SaveKelasWorker {
    private final KelasController controller;
    public SaveKelasWorker(KelasController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(java.util.Map<String,Object> data, Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.create(data), success, error);
    }
}
