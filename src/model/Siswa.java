package model;

public class Siswa {
    private Long id_siswa;
    private String nama;
    private String jenis_kelamin;
    private String nisn;
    private Long id_kelas;
    private String nama_kelas;
    private String tingkat;
    public Siswa() {}
    public Long getId_siswa() { return id_siswa; }
    public void setId_siswa(Long value) { this.id_siswa = value; }
    public String getNama() { return nama; }
    public void setNama(String value) { this.nama = value; }
    public String getJenis_kelamin() { return jenis_kelamin; }
    public void setJenis_kelamin(String value) { this.jenis_kelamin = value; }
    public String getNisn() { return nisn; }
    public void setNisn(String value) { this.nisn = value; }
    public Long getId_kelas() { return id_kelas; }
    public void setId_kelas(Long value) { this.id_kelas = value; }
    public String getNama_kelas() { return nama_kelas; }
    public void setNama_kelas(String value) { this.nama_kelas = value; }
    public String getTingkat() { return tingkat; }
    public void setTingkat(String value) { this.tingkat = value; }
}