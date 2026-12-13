package api;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

public final class ApiClient {
    private final String baseUrl;
    private final HttpClient http;
    private final Gson gson = new Gson();

    public ApiClient() {
        this(System.getProperty("sieja.api.url", "http://127.0.0.1/smp-siakad-application-php/public"));
    }

    public ApiClient(String baseUrl) {
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        if (this.baseUrl.isBlank())
            throw new IllegalArgumentException("URL API belum diatur.");
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public JsonElement get(String path) {
        return request("GET", path, null);
    }

    public JsonElement get(String path, Map<String, ?> query) {
        StringBuilder q = new StringBuilder();
        if (query != null)
            query.forEach((k, v) -> {
                if (v != null && !v.toString().isBlank()) {
                    q.append(q.length() == 0 ? "?" : "&")
                            .append(enc(k)).append("=").append(enc(v.toString()));
                }
            });
        return get(path + q);
    }

    public JsonElement post(String path, Object body) {
        return request("POST", path, body);
    }

    public JsonElement put(String path, Object body) {
        return request("PUT", path, body);
    }

    public JsonElement patch(String path, Object body) {
        return request("PATCH", path, body);
    }

    public JsonElement delete(String path) {
        return request("DELETE", path, null);
    }

    private JsonElement request(String method, String path, Object body) {
        try {
            String url = baseUrl + (path.startsWith("/") ? path : "/" + path);
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(30))
                    .header("Accept", "application/json");
            if (body == null)
                b.method(method, HttpRequest.BodyPublishers.noBody());
            else
                b.header("Content-Type", "application/json; charset=utf-8")
                        .method(method, HttpRequest.BodyPublishers.ofString(gson.toJson(body), StandardCharsets.UTF_8));

            HttpResponse<String> response = http.send(b.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            JsonElement parsed = response.body() == null || response.body().isBlank()
                    ? new JsonObject()
                    : JsonParser.parseString(response.body());

            JsonObject envelope = parsed.isJsonObject() ? parsed.getAsJsonObject() : new JsonObject();
            boolean httpOk = response.statusCode() >= 200 && response.statusCode() < 300;
            boolean apiOk = !envelope.has("success") || envelope.get("success").getAsBoolean();
            if (!httpOk || !apiOk) {
                String message = envelope.has("message")
                        ? envelope.get("message").getAsString()
                        : "Permintaan API gagal (HTTP " + response.statusCode() + ").";
                throw new ApiException(message, response.statusCode());
            }
            return envelope.has("data") ? envelope.get("data") : parsed;
        } catch (ApiException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException("Permintaan API dibatalkan.", 0);
        } catch (IOException | IllegalArgumentException ex) {
            throw new ApiException("Tidak dapat menghubungi Application Tier: " + ex.getMessage(), 0);
        }
    }

    private static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
