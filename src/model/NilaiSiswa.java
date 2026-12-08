package model;

public class NilaiSiswa {
    private Long id_nilai;
    private Long id_siswa;
    private Long id_mapel;
    private Double nilai_tugas;
    private Double nilai_uts;
    private Double nilai_uas;
    private Double nilai_akhir;
    private String nama_siswa;
    private String nama_mapel;
    private String nama_kelas;
    public NilaiSiswa() {}
    public Long getId_nilai() { return id_nilai; }
    public void setId_nilai(Long value) { this.id_nilai = value; }
    public Long getId_siswa() { return id_siswa; }
    public void setId_siswa(Long value) { this.id_siswa = value; }
    public Long getId_mapel() { return id_mapel; }
    public void setId_mapel(Long value) { this.id_mapel = value; }
    public Double getNilai_tugas() { return nilai_tugas; }
    public void setNilai_tugas(Double value) { this.nilai_tugas = value; }
    public Double getNilai_uts() { return nilai_uts; }
    public void setNilai_uts(Double value) { this.nilai_uts = value; }
    public Double getNilai_uas() { return nilai_uas; }
    public void setNilai_uas(Double value) { this.nilai_uas = value; }
    public Double getNilai_akhir() { return nilai_akhir; }
    public void setNilai_akhir(Double value) { this.nilai_akhir = value; }
    public String getNama_siswa() { return nama_siswa; }
    public void setNama_siswa(String value) { this.nama_siswa = value; }
    public String getNama_mapel() { return nama_mapel; }
    public void setNama_mapel(String value) { this.nama_mapel = value; }
    public String getNama_kelas() { return nama_kelas; }
    public void setNama_kelas(String value) { this.nama_kelas = value; }
}