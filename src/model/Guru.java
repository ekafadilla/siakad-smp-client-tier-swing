package model;

public class Guru {
    private Long id_guru;
    private String nama;
    private String jenis_kelamin;
    private String nip;
    public Guru() {}
    public Long getId_guru() { return id_guru; }
    public void setId_guru(Long value) { this.id_guru = value; }
    public String getNama() { return nama; }
    public void setNama(String value) { this.nama = value; }
    public String getJenis_kelamin() { return jenis_kelamin; }
    public void setJenis_kelamin(String value) { this.jenis_kelamin = value; }
    public String getNip() { return nip; }
    public void setNip(String value) { this.nip = value; }
}