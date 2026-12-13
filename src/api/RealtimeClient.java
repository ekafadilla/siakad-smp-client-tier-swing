package api;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.SwingUtilities;


public final class RealtimeClient implements WebSocket.Listener {

    /** Dipanggil di EDT setiap ada perubahan data di Application Tier. */
    public interface ChangeListener {
        void onChange(String resource, String action);
    }

    /** Nama resource khusus: "muat ulang semuanya" (dikirim setelah koneksi tersambung kembali). */
    public static final String RESYNC = "*";

    private static final RealtimeClient INSTANCE = new RealtimeClient();

    private final String url = System.getProperty("sieja.ws.url", "ws://127.0.0.1:3000");
    private final HttpClient http = HttpClient.newHttpClient();
    private final List<ChangeListener> listeners = new CopyOnWriteArrayList<>();
    private final ScheduledExecutorService scheduler =
        Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "sieja-realtime");
            t.setDaemon(true);
            return t;
        });
    private final AtomicBoolean started = new AtomicBoolean(false);
    private final AtomicBoolean reconnectQueued = new AtomicBoolean(false);
    private final StringBuilder buffer = new StringBuilder();
    private volatile boolean connected = false;
    private volatile boolean everConnected = false;

    private RealtimeClient() {
    }

    public static RealtimeClient getInstance() {
        return INSTANCE;
    }

    public void start() {
        if (started.compareAndSet(false, true)) {
            connect();
        }
    }

    public boolean isConnected() {
        return connected;
    }

    public void addListener(ChangeListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(ChangeListener listener) {
        listeners.remove(listener);
    }

    private void connect() {
        try {
            http.newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .buildAsync(URI.create(url), this)
                .whenComplete((ws, error) -> {
                    if (error != null) {
                        scheduleReconnect();
                    }
                });
        } catch (RuntimeException ex) {
            scheduleReconnect();
        }
    }

    private void scheduleReconnect() {
        connected = false;

        if (reconnectQueued.compareAndSet(false, true)) {
            scheduler.schedule(() -> {
                reconnectQueued.set(false);
                connect();
            }, 3, TimeUnit.SECONDS);
        }
    }

    @Override
    public void onOpen(WebSocket webSocket) {
        connected = true;

        if (everConnected) {
            SwingUtilities.invokeLater(() -> {
                for (ChangeListener listener : listeners) {
                    listener.onChange(RESYNC, "reconnected");
                }
            });
        }
        everConnected = true;
        synchronized (buffer) {
            buffer.setLength(0);
        }
        webSocket.request(1);
    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
        String message = null;

        synchronized (buffer) {
            buffer.append(data);

            if (last) {
                message = buffer.toString();
                buffer.setLength(0);
            }
        }

        if (message != null) {
            handle(message);
        }

        webSocket.request(1);
        return null;
    }

    @Override
    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
        scheduleReconnect();
        return null;
    }

    @Override
    public void onError(WebSocket webSocket, Throwable error) {
        scheduleReconnect();
    }

    private void handle(String text) {
        try {
            JsonElement parsed = JsonParser.parseString(text);

            if (!parsed.isJsonObject()) {
                return;
            }

            JsonObject root = parsed.getAsJsonObject();
            String event = root.has("event") && !root.get("event").isJsonNull()
                ? root.get("event").getAsString() : "";

            if (!event.endsWith(".changed")) {
                return; // mis. event "connection"
            }

            String resource = event.substring(0, event.length() - ".changed".length());
            String action = "";

            if (root.has("data") && root.get("data").isJsonObject()) {
                JsonObject data = root.getAsJsonObject("data");

                if (data.has("action") && !data.get("action").isJsonNull()) {
                    action = data.get("action").getAsString();
                }
            }

            final String finalAction = action;

            SwingUtilities.invokeLater(() -> {
                for (ChangeListener listener : listeners) {
                    listener.onChange(resource, finalAction);
                }
            });
        } catch (RuntimeException ex) {
            // Pesan tidak valid diabaikan.
        }
    }
}
