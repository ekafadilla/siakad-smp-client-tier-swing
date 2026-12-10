package api;

import com.google.gson.JsonElement;
import java.util.LinkedHashMap;
import java.util.Map;

public class ResourceApiClient {
    protected final ApiClient api;
    private final String endpoint;

    public ResourceApiClient(ApiClient api, String endpoint) {
        this.api = api;
        this.endpoint = endpoint;
    }
    public JsonElement getAll() { return api.get(endpoint); }
    /** Mengambil satu halaman data: {items, total, page, limit, total_pages}. */
    public JsonElement getPage(int page, int limit, String search) {
        return getPage(page, limit, search, null);
    }

    /** Mengambil satu halaman data dengan parameter filter tambahan. */
    public JsonElement getPage(
        int page,
        int limit,
        String search,
        Map<String, Object> filters
    ) {
        Map<String, Object> query = new LinkedHashMap<>();
        query.put("page", page);
        query.put("limit", limit);
        query.put("q", search);

        if (filters != null) {
            filters.forEach((key, value) -> {
                if (key != null && value != null) {
                    query.put(key, value);
                }
            });
        }

        return api.get(endpoint, query);
    }
    public JsonElement getById(long id) { return api.get(endpoint + "/show?id=" + id); }
    public JsonElement create(Map<String, Object> payload) { return api.post(endpoint, payload); }
    public JsonElement update(long id, Map<String, Object> payload) {
        return api.put(endpoint + "?id=" + id, payload);
    }
    public JsonElement delete(long id) { return api.delete(endpoint + "?id=" + id); }
}
