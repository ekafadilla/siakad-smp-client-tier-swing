package model;

public class AmpuMapel {
    private Long id_ampu;
    private Long id_guru;
    private Long id_mapel;
    private String nama_guru;
    private String nama_mapel;
    public AmpuMapel() {}
    public Long getId_ampu() { return id_ampu; }
    public void setId_ampu(Long value) { this.id_ampu = value; }
    public Long getId_guru() { return id_guru; }
    public void setId_guru(Long value) { this.id_guru = value; }
    public Long getId_mapel() { return id_mapel; }
    public void setId_mapel(Long value) { this.id_mapel = value; }
    public String getNama_guru() { return nama_guru; }
    public void setNama_guru(String value) { this.nama_guru = value; }
    public String getNama_mapel() { return nama_mapel; }
    public void setNama_mapel(String value) { this.nama_mapel = value; }
}