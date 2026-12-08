package worker.nilai;
import controller.NilaiSiswaController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class LoadNilaiSiswaWorker {
    private final NilaiSiswaController controller;
    public LoadNilaiSiswaWorker(NilaiSiswaController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.getAll(), success, error);
    }
}
