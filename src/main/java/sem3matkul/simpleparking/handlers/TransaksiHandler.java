package sem3matkul.simpleparking.handlers;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

import sem3matkul.simpleparking.koneksi.KoneksiParkir;
import sem3matkul.simpleparking.models.Transaksi;

public class TransaksiHandler {
    public int tambah(Transaksi t) throws SQLException {
        String sql = "INSERT INTO tbl_transaksi "
                + "(no_tiket, plat_no, mobil, masuk_parkir, keluar_parkir, pembayaran, id_member) "
                + "VALUES (?,?,?,?,?,?,?)";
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

    /** Mencatat waktu keluar dengan pembayaran default 0. */
    public int keluarkan(int id, LocalDateTime keluar) throws SQLException {
        return keluarkan(id, keluar, 0);
    }

    /** Mencatat waktu keluar dan nominal pembayaran. Mengembalikan 0 bila tiket sudah keluar atau dihapus. */
    public int keluarkan(int id, LocalDateTime keluar, int pembayaran) throws SQLException {
        String sql = "UPDATE tbl_transaksi SET keluar_parkir = ?, pembayaran = ? "
                + "WHERE id = ? AND keluar_parkir IS NULL";
        try (Connection conn = KoneksiParkir.DB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, keluar);
            ps.setInt(2, Math.max(0, pembayaran));
            ps.setInt(3, id);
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
                        rs.getInt("pembayaran"),
                        rs.getObject("id_member", Integer.class)));
            }
        }
        return hasil;
    }

    public int ubah(Transaksi t) throws SQLException {
        String sql = "UPDATE tbl_transaksi SET no_tiket = ?, plat_no = ?, mobil = ?, masuk_parkir = ?, "
                + "keluar_parkir = ?, pembayaran = ?, id_member = ? WHERE id = ?";
        try (Connection conn = KoneksiParkir.DB.getKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            isiKolom(ps, t);
            ps.setInt(8, t.id);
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
        int nominal;
        if (t.id_member != null) {
            nominal = 0;
        } else {
            nominal = Math.max(0, t.pembayaran);
            if (t.keluar_parkir != null && nominal == 0) {
                int hitung = Transaksi.hitungTarif(t.masuk_parkir, t.keluar_parkir, null);
                nominal = hitung > 0 ? hitung : Transaksi.TARIF_JAM_PERTAMA;
            }
        }
        ps.setString(1, t.no_tiket);
        ps.setString(2, t.plat_no);
        ps.setString(3, t.mobil);
        ps.setObject(4, t.masuk_parkir);
        ps.setObject(5, t.keluar_parkir, Types.TIMESTAMP);
        ps.setInt(6, nominal);
        ps.setObject(7, t.id_member, Types.INTEGER);
    }
}
