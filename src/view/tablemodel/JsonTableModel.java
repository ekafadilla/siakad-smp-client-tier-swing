package view.tablemodel;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class JsonTableModel extends AbstractTableModel {
    private final String[] columns;
    private final String[] keys;
    private final List<JsonObject> rows = new ArrayList<>();
    public JsonTableModel(String[] columns, String[] keys) {
        if (columns.length != keys.length) throw new IllegalArgumentException("Kolom dan key harus sama jumlahnya.");
        this.columns = columns.clone(); this.keys = keys.clone();
    }
    public void setData(JsonElement data) {
        rows.clear();
        if (data != null && data.isJsonArray()) {
            JsonArray array = data.getAsJsonArray();
            for (JsonElement e : array) if (e.isJsonObject()) rows.add(e.getAsJsonObject());
        }
        fireTableDataChanged();
    }
    public JsonObject getRow(int index) { return rows.get(index); }
    @Override public int getRowCount() { return rows.size(); }
    @Override public int getColumnCount() { return columns.length; }
    @Override public String getColumnName(int column) { return columns[column]; }
    @Override public Object getValueAt(int row, int column) {
        JsonElement v = rows.get(row).get(keys[column]);
        return v == null || v.isJsonNull() ? "" : v.isJsonPrimitive() ? v.getAsString() : v.toString();
    }
    @Override public boolean isCellEditable(int row, int column) { return false; }
}
