package worker.siswa;
import controller.SiswaController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class DeleteSiswaWorker {
    private final SiswaController controller;
    public DeleteSiswaWorker(SiswaController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(long id, Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.delete(id), success, error);
    }
}
