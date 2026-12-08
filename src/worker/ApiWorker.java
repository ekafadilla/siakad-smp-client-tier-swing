package worker;
import javax.swing.SwingWorker;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class ApiWorker<T> extends SwingWorker<T,Void> {
    private final Callable<T> task;
    private final Consumer<T> success;
    private final Consumer<Throwable> error;
    private final Runnable finished;
    public ApiWorker(Callable<T> task, Consumer<T> success, Consumer<Throwable> error, Runnable finished) {
        this.task = task;
        this.success = success == null ? value -> {} : success;
        this.error = error == null ? ex -> {} : error;
        this.finished = finished == null ? () -> {} : finished;
    }
    @Override protected T doInBackground() throws Exception { return task.call(); }
    @Override protected void done() {
        try { if (!isCancelled()) success.accept(get()); }
        catch (InterruptedException ex) { Thread.currentThread().interrupt(); error.accept(ex); }
        catch (ExecutionException ex) { error.accept(ex.getCause() == null ? ex : ex.getCause()); }
        finally { finished.run(); }
    }
    public static <T> ApiWorker<T> execute(Callable<T> task, Consumer<T> success, Consumer<Throwable> error) {
        return execute(task, success, error, null);
    }
    public static <T> ApiWorker<T> execute(Callable<T> task, Consumer<T> success, Consumer<Throwable> error, Runnable finished) {
        ApiWorker<T> worker = new ApiWorker<>(task, success, error, finished);
        worker.execute();
        return worker;
    }
}
