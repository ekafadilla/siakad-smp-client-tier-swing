package model;

public class Jadwal {
    private Long id_jadwal;
    private Long id_ampu;
    private Long id_hari;
    private Long id_kelas;
    private String waktu_mulai;
    private String waktu_selesai;
    private String nama_hari;
    private String nama_kelas;
    private String nama_guru;
    private String nama_mapel;
    public Jadwal() {}
    public Long getId_jadwal() { return id_jadwal; }
    public void setId_jadwal(Long value) { this.id_jadwal = value; }
    public Long getId_ampu() { return id_ampu; }
    public void setId_ampu(Long value) { this.id_ampu = value; }
    public Long getId_hari() { return id_hari; }
    public void setId_hari(Long value) { this.id_hari = value; }
    public Long getId_kelas() { return id_kelas; }
    public void setId_kelas(Long value) { this.id_kelas = value; }
    public String getWaktu_mulai() { return waktu_mulai; }
    public void setWaktu_mulai(String value) { this.waktu_mulai = value; }
    public String getWaktu_selesai() { return waktu_selesai; }
    public void setWaktu_selesai(String value) { this.waktu_selesai = value; }
    public String getNama_hari() { return nama_hari; }
    public void setNama_hari(String value) { this.nama_hari = value; }
    public String getNama_kelas() { return nama_kelas; }
    public void setNama_kelas(String value) { this.nama_kelas = value; }
    public String getNama_guru() { return nama_guru; }
    public void setNama_guru(String value) { this.nama_guru = value; }
    public String getNama_mapel() { return nama_mapel; }
    public void setNama_mapel(String value) { this.nama_mapel = value; }
}