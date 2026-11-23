package sem3matkul.pertemuan10.model;

import java.time.LocalDate;

/** Pemetaan tabel Pinjam(id, id_siswa, id_buku, id_petugas (gk wajib), tanggal_pinjam, tanggal_jatuh_tempo, tanggal_kembali, status, denda). */
public class Pinjam {
    private int id;
    private int idSiswa;
    private String idAnggota;
    private String namaSiswa;
    private String nimSiswa;
    private int idBuku;
    private String namaBuku;
    private Integer idPetugas;
    private String namaPetugas;
    private LocalDate tanggalPinjam;
    private LocalDate tanggalJatuhTempo;
    private LocalDate tanggalKembali;
    private String status;
    private double denda;

    public Pinjam() {
    }

    public Pinjam(int id, int idSiswa, String namaSiswa, String nimSiswa,
                    int idBuku, String namaBuku, Integer idPetugas, String namaPetugas,
                    LocalDate tanggalPinjam, LocalDate tanggalJatuhTempo, LocalDate tanggalKembali,
                    String status, double denda) {
        this.id = id;
        this.idSiswa = idSiswa;
        this.namaSiswa = namaSiswa;
        this.nimSiswa = nimSiswa;
        this.idBuku = idBuku;
        this.namaBuku = namaBuku;
        this.idPetugas = idPetugas;
        this.namaPetugas = namaPetugas;
        this.tanggalPinjam = tanggalPinjam;
        this.tanggalJatuhTempo = tanggalJatuhTempo;
        this.tanggalKembali = tanggalKembali;
        this.status = status;
        this.denda = denda;
    }

    public Pinjam(int id, String id_anggota, int idBuku, LocalDate tanggalPinjam, LocalDate tanggalKembali) {
        this.id = id;
        this.idAnggota = id_anggota;
        this.idBuku = idBuku;
        this.tanggalPinjam = tanggalPinjam;
        this.tanggalKembali = tanggalKembali;
    }

    public Pinjam(String idAnggota, int idBuku, LocalDate tanggalPinjam, LocalDate tanggalKembali) {
        this.idBuku = idBuku;
        this.idAnggota = idAnggota;
        this.tanggalPinjam = tanggalPinjam;
        this.tanggalKembali = tanggalKembali;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getIdSiswa() {
        return idSiswa;
    }

    public void setIdSiswa(int idSiswa) {
        this.idSiswa = idSiswa;
    }

    // Id idAnggota
    public String getIdAnggota() {
        return idAnggota;
    }

    public String getNamaSiswa() {
        return namaSiswa;
    }

    public void setNamaSiswa(String namaSiswa) {
        this.namaSiswa = namaSiswa;
    }

    public String getNimSiswa() {
        return nimSiswa;
    }

    public void setNimSiswa(String nimSiswa) {
        this.nimSiswa = nimSiswa;
    }

    public String getnimSiswa() {
        return nimSiswa;
    }

    public void setnimSiswa(String nimSiswa) {
        this.nimSiswa = nimSiswa;
    }

    public int getIdBuku() {
        return idBuku;
    }

    public void setIdBuku(int idBuku) {
        this.idBuku = idBuku;
    }

    public String getNamaBuku() {
        return namaBuku;
    }

    public void setNamaBuku(String namaBuku) {
        this.namaBuku = namaBuku;
    }

    public Integer getIdPetugas() {
        return idPetugas;
    }

    public void setIdPetugas(Integer idPetugas) {
        this.idPetugas = idPetugas;
    }

    public String getNamaPetugas() {
        return namaPetugas;
    }

    public void setNamaPetugas(String namaPetugas) {
        this.namaPetugas = namaPetugas;
    }

    public LocalDate getTanggalPinjam() {
        return tanggalPinjam;
    }

    public void setTanggalPinjam(LocalDate tanggalPinjam) {
        this.tanggalPinjam = tanggalPinjam;
    }

    public LocalDate getTanggalJatuhTempo() {
        return tanggalJatuhTempo;
    }

    public void setTanggalJatuhTempo(LocalDate tanggalJatuhTempo) {
        this.tanggalJatuhTempo = tanggalJatuhTempo;
    }

    public LocalDate getTanggalKembali() {
        return tanggalKembali;
    }

    public void setTanggalKembali(LocalDate tanggalKembali) {
        this.tanggalKembali = tanggalKembali;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public double getDenda() {
        return denda;
    }

    public void setDenda(double denda) {
        this.denda = denda;
    }

    public String getDendaFormat() {
        return String.format("Rp %,.0f", denda);
    }
}
