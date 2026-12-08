package controller;
import api.ResourceApiClient;
import com.google.gson.JsonElement;
import java.util.Map;

public class CrudController {
    protected final ResourceApiClient api;
    public CrudController(ResourceApiClient api) { this.api = api; }
    public JsonElement getAll() { return api.getAll(); }
    public JsonElement getById(long id) { return api.getById(id); }
    public JsonElement create(Map<String,Object> data) { return api.create(data); }
    public JsonElement update(long id, Map<String,Object> data) { return api.update(id,data); }
    public JsonElement delete(long id) { return api.delete(id); }
}
