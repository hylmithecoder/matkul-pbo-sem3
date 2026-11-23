package sem3matkul.pertemuan10.dao;

import sem3matkul.pertemuan10.koneksi.KoneksiDB;
import sem3matkul.pertemuan10.model.Pinjam;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;

public class PinjamDAO {

    // private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    /** ID buku dibuat otomatis, jadi duplikat dicek dari judul dan penulis. */
    public boolean cariByJudulPenulis(String id_anggota) throws SQLException {
        String sql = "SELECT id FROM dipinjam WHERE id_anggota = ?";
        try (Connection conn = KoneksiDB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id_anggota);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public List<Pinjam> ambilByAnggota(String idAnggota) throws SQLException {
        List<Pinjam> hasil = new ArrayList<>();
        String sql = "SELECT * FROM dipinjam WHERE id_anggota = ? ORDER BY id DESC";
        try (Connection conn = KoneksiDB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idAnggota);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new Pinjam(
                            rs.getInt("id"),
                            rs.getString("id_anggota"),
                            rs.getInt("id_buku"),
                            rs.getObject("tanggal_pinjam", LocalDate.class),
                            rs.getObject("tanggal_kembali", LocalDate.class)
                    ));
                }
            }
        }
        return hasil;
    }

    public int tambah(Pinjam b) throws SQLException {
        String sql = "INSERT INTO dipinjam (id_anggota, id_buku, tanggal_pinjam, tanggal_kembali) VALUES (?, ?, ?, ?)";
        try (Connection conn = KoneksiDB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, b.getIdAnggota());
            ps.setInt(2, b.getIdBuku());
            ps.setObject(3, b.getTanggalPinjam());   // LocalDate langsung masuk ke kolom DATE
            ps.setObject(4, b.getTanggalKembali());  // aman juga kalau null
            return ps.executeUpdate();
        }
    }

    public int update(Pinjam a) throws SQLException {
        String sql = "UPDATE dipinjam SET id_anggota = ?, id_buku = ?, tanggal_pinjam = ?, tanggal_kembali = ? WHERE id_anggota = ? AND id_buku = ?";
        try (Connection conn = KoneksiDB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getIdAnggota());
            ps.setInt(2, a.getIdBuku());
            ps.setObject(3, a.getTanggalPinjam());   // LocalDate langsung masuk ke kolom DATE
            ps.setObject(4, a.getTanggalKembali());  // aman juga kalau null
            ps.setString(5, a.getIdAnggota());
            ps.setInt(6, a.getIdBuku());
            // ps.setString(6, a.getNama());
            // ps.setString(7, a.getPenulis());
            return ps.executeUpdate();
        }
    }

    public int Hapus(int getId, String getIdSiswa) throws SQLException{
        String sql = "DELETE FROM dipinjam WHERE id_buku = ? AND id_anggota = ?";
        try (Connection conn = KoneksiDB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)){
                ps.setInt(1, getId);
                ps.setString(1, getIdSiswa);
                return ps.executeUpdate();
             }
    }

    public List<Pinjam> semua() throws SQLException {
        List<Pinjam> hasil = new ArrayList<>();
        // LEFT JOIN: data pinjam tetap tampil walau anggota/bukunya sudah terhapus
        String sql = "SELECT d.id, d.id_anggota, d.id_buku, d.tanggal_pinjam, d.tanggal_kembali, "
                + "a.nama AS nama_anggota, b.nama AS judul_buku "
                + "FROM dipinjam d "
                + "LEFT JOIN anggota a ON a.id_anggota = d.id_anggota "
                + "LEFT JOIN buku b ON b.id = d.id_buku "
                + "ORDER BY d.id";
        try (Connection conn = KoneksiDB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Pinjam p = new Pinjam(
                        rs.getInt("id"),
                        rs.getString("id_anggota"),
                        rs.getInt("id_buku"),
                        rs.getObject("tanggal_pinjam", LocalDate.class),
                        rs.getObject("tanggal_kembali", LocalDate.class)
                );
                p.setNamaSiswa(rs.getString("nama_anggota"));
                p.setNamaBuku(rs.getString("judul_buku"));
                hasil.add(p);
            }
        }
        return hasil;
    }

    public List<Pinjam> ambilByKodeAnggotaDanBuku(String anggota, int idBuku) throws SQLException {
        List<Pinjam> hasil = new ArrayList<>();
        String sql = "SELECT * FROM dipinjam WHERE id_anggota = ? AND id_buku = ?";
        try (Connection conn = KoneksiDB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)){
                ps.setString(1, anggota);
                ps.setInt(2, idBuku);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        hasil.add(new Pinjam(
                                rs.getInt("id"),
                                rs.getString("id_anggota"),
                                rs.getInt("id_buku"),
                                rs.getObject("tanggal_pinjam", LocalDate.class),
                                rs.getObject("tanggal_kembali", LocalDate.class)
                        ));
                    }
             }
        }
        return hasil;
    }

    // public List<String> daftarJudul() throws SQLException {
    //     List<String> hasil = new ArrayList<>();
    //     String sql = "SELECT DISTINCT nama FROM buku ORDER BY nama";
    //     try (Connection conn = KoneksiDB.getKoneksi();
    //          PreparedStatement ps = conn.prepareStatement(sql);
    //          ResultSet rs = ps.executeQuery()) {
    //         while (rs.next()) hasil.add(rs.getString("nama"));
    //     }
    //     return hasil;
    // }

    // public List<String> daftarPenulis() throws SQLException {
    //     List<String> hasil = new ArrayList<>();
    //     String sql = "SELECT DISTINCT penulis FROM buku ORDER BY penulis";
    //     try (Connection conn = KoneksiDB.getKoneksi();
    //          PreparedStatement ps = conn.prepareStatement(sql);
    //          ResultSet rs = ps.executeQuery()) {
    //         while (rs.next()) hasil.add(rs.getString("penulis"));
    //     }
    //     return hasil;
    // }

}
