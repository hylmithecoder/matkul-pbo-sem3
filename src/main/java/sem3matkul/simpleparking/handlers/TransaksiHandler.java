package sem3matkul.simpleparking.handlers;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

import sem3matkul.simpleparking.koneksi.KoneksiParkir;
import sem3matkul.simpleparking.models.Transaksi;

public class TransaksiHandler {
    public int tambah(Transaksi t) throws SQLException {
        String sql = "INSERT INTO tbl_transaksi (no_tiket, plat_no, mobil, masuk_parkir, keluar_parkir, id_member) "
                + "VALUES (?,?,?,?,?,?)";
        try (Connection conn = KoneksiParkir.DB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            isiKolom(ps, t);
            return ps.executeUpdate();
        }
    }

    public List<Transaksi> semua() throws SQLException {
        return ambil("SELECT * FROM tbl_transaksi ORDER BY id");
    }

    /** Kendaraan yang sudah masuk tetapi belum keluar, yang paling lama parkir lebih dulu. */
    public List<Transaksi> masihParkir() throws SQLException {
        return ambil("SELECT * FROM tbl_transaksi WHERE keluar_parkir IS NULL ORDER BY masuk_parkir, id");
    }

    /** Mencatat waktu keluar. Mengembalikan 0 bila tiket sudah keluar atau sudah dihapus. */
    public int keluarkan(int id, LocalDateTime keluar) throws SQLException {
        String sql = "UPDATE tbl_transaksi SET keluar_parkir = ? WHERE id = ? AND keluar_parkir IS NULL";
        try (Connection conn = KoneksiParkir.DB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, keluar);
            ps.setInt(2, id);
            return ps.executeUpdate();
        }
    }

    private List<Transaksi> ambil(String sql) throws SQLException {
        List<Transaksi> hasil = new ArrayList<>();
        try (Connection conn = KoneksiParkir.DB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                hasil.add(new Transaksi(
                        rs.getInt("id"),
                        rs.getString("no_tiket"),
                        rs.getString("plat_no"),
                        rs.getString("mobil"),
                        rs.getObject("masuk_parkir", LocalDateTime.class),
                        rs.getObject("keluar_parkir", LocalDateTime.class),
                        rs.getObject("id_member", Integer.class)));
            }
        }
        return hasil;
    }

    public int ubah(Transaksi t) throws SQLException {
        String sql = "UPDATE tbl_transaksi SET no_tiket = ?, plat_no = ?, mobil = ?, masuk_parkir = ?, "
                + "keluar_parkir = ?, id_member = ? WHERE id = ?";
        try (Connection conn = KoneksiParkir.DB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            isiKolom(ps, t);
            ps.setInt(7, t.id);
            return ps.executeUpdate();
        }
    }

    public int hapus(int id) throws SQLException {
        String sql = "DELETE FROM tbl_transaksi WHERE id = ?";
        try (Connection conn = KoneksiParkir.DB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }

    private void isiKolom(PreparedStatement ps, Transaksi t) throws SQLException {
        ps.setString(1, t.no_tiket);
        ps.setString(2, t.plat_no);
        ps.setString(3, t.mobil);
        ps.setObject(4, t.masuk_parkir);
        ps.setObject(5, t.keluar_parkir, Types.TIMESTAMP);
        ps.setObject(6, t.id_member, Types.INTEGER);
    }
}
