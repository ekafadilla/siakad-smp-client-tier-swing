package worker.nilai;
import controller.NilaiSiswaController;
import worker.ApiWorker;
import java.util.Map;
import java.util.function.Consumer;
import com.google.gson.JsonElement;

public final class DeleteNilaiSiswaWorker {
    private final NilaiSiswaController controller;
    public DeleteNilaiSiswaWorker(NilaiSiswaController controller) { this.controller = controller; }
    public ApiWorker<JsonElement> execute(long id, Consumer<JsonElement> success, Consumer<Throwable> error) {
        return ApiWorker.execute(() -> controller.delete(id), success, error);
    }
}
