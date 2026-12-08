package model;

public class Kelas {
    private Long id_kelas;
    private String nama;
    private Long wali_kelas;
    private String tingkat;
    private String nama_wali_kelas;
    public Kelas() {}
    public Long getId_kelas() { return id_kelas; }
    public void setId_kelas(Long value) { this.id_kelas = value; }
    public String getNama() { return nama; }
    public void setNama(String value) { this.nama = value; }
    public Long getWali_kelas() { return wali_kelas; }
    public void setWali_kelas(Long value) { this.wali_kelas = value; }
    public String getTingkat() { return tingkat; }
    public void setTingkat(String value) { this.tingkat = value; }
    public String getNama_wali_kelas() { return nama_wali_kelas; }
    public void setNama_wali_kelas(String value) { this.nama_wali_kelas = value; }
}