package api;

import com.google.gson.JsonElement;
import java.util.Map;

public class ResourceApiClient {
    protected final ApiClient api;
    private final String endpoint;

    public ResourceApiClient(ApiClient api, String endpoint) {
        this.api = api;
        this.endpoint = endpoint;
    }
    public JsonElement getAll() { return api.get(endpoint); }
    public JsonElement getById(long id) { return api.get(endpoint + "/show?id=" + id); }
    public JsonElement create(Map<String, Object> payload) { return api.post(endpoint, payload); }
    public JsonElement update(long id, Map<String, Object> payload) {
        return api.put(endpoint + "?id=" + id, payload);
    }
    public JsonElement delete(long id) { return api.delete(endpoint + "?id=" + id); }
}
