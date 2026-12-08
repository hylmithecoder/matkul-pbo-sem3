package sem3matkul.simpleparking.koneksi;

import sem3matkul.core.KoneksiDB;
import sem3matkul.simpleparking.models.Transaksi;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;

/**
 * Koneksi, migrasi kolom, dan seeding awal untuk modul SimpleParking.
 */
public final class KoneksiParkir {

    public static final String SKEMA_PARKIR = "/sem3matkul/simpleparking/scheme/parkir.sql";
    public static final KoneksiDB DB = new KoneksiDB("db_system_parking");

    private KoneksiParkir() {
    }

    /**
     * Memastikan seluruh tabel tersedia, menambahkan kolom {@code pembayaran} bila belum ada,
     * memperbaiki nominal pembayaran data lama (non-member keluar tidak boleh Rp 0, member = Rp 0),
     * dan mengisi data awal (seed) otomatis jika database masih kosong.
     */
    public static void siapkanDatabase() throws SQLException {
        DB.siapkanTabel(SKEMA_PARKIR);
        pastikanKolomPembayaran();
        seedData(true);
        perbaikiPembayaran();
    }

    /** Menambahkan kolom {@code pembayaran} untuk tabel lama yang dibuat sebelum pembaruan skema. */
    private static void pastikanKolomPembayaran() throws SQLException {
        try (Connection conn = DB.getKoneksi();
             ResultSet cols = conn.getMetaData().getColumns(conn.getCatalog(), null, "tbl_transaksi", "pembayaran")) {
            if (!cols.next()) {
                try (Statement st = conn.createStatement()) {
                    st.execute("ALTER TABLE tbl_transaksi ADD COLUMN pembayaran INT NOT NULL DEFAULT 0 AFTER keluar_parkir");
                }
            }
        }
    }

    /**
     * Menyelaraskan nilai pembayaran pada data transaksi yang sudah ada:
     * - Member selalu Rp 0.
     * - Non-member yang sudah keluar (keluar_parkir IS NOT NULL) namun pembayaran masih 0
     *   akan dihitung otomatis berdasarkan durasi parkir (minimal Rp 5.000).
     */
    public static int perbaikiPembayaran() throws SQLException {
        int diperbarui = 0;
        try (Connection conn = DB.getKoneksi()) {
            try (Statement st = conn.createStatement()) {
                diperbarui += st.executeUpdate(
                        "UPDATE tbl_transaksi SET pembayaran = 0 WHERE id_member IS NOT NULL AND pembayaran <> 0");
            }

            String pilih = "SELECT id, masuk_parkir, keluar_parkir FROM tbl_transaksi "
                    + "WHERE id_member IS NULL AND keluar_parkir IS NOT NULL AND pembayaran <= 0";
            String ubah = "UPDATE tbl_transaksi SET pembayaran = ? WHERE id = ?";

            try (PreparedStatement psPilih = conn.prepareStatement(pilih);
                 ResultSet rs = psPilih.executeQuery();
                 PreparedStatement psUbah = conn.prepareStatement(ubah)) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    LocalDateTime masuk = rs.getObject("masuk_parkir", LocalDateTime.class);
                    LocalDateTime keluar = rs.getObject("keluar_parkir", LocalDateTime.class);
                    int tarif = Transaksi.hitungTarif(masuk, keluar, null);
                    if (tarif <= 0) {
                        tarif = Transaksi.TARIF_JAM_PERTAMA;
                    }
                    psUbah.setInt(1, tarif);
                    psUbah.setInt(2, id);
                    diperbarui += psUbah.executeUpdate();
                }
            }
        }
        return diperbarui;
    }

    /**
     * Mengisi data dummy awal (user, member, transaksi lengkap dengan pembayaran).
     * Aman dipanggil ulang karena memakai {@code INSERT IGNORE}.
     *
     * @param hanyaJikaKosong bila {@code true}, hanya men-seed jika ketiga tabel masih kosong.
     * @return total baris baru yang berhasil dimasukkan.
     */
    public static int seedData(boolean hanyaJikaKosong) throws SQLException {
        try (Connection conn = DB.getKoneksi()) {
            if (hanyaJikaKosong && !semuaTabelKosong(conn)) {
                return 0;
            }

            int totalBaru = 0;
            try (Statement st = conn.createStatement()) {
                totalBaru += st.executeUpdate(
                        "INSERT IGNORE INTO tbl_user (nama, email, otoritas, no_hp) VALUES " +
                        "('Admin Parkir', 'admin@parkir.id', 'admin', '081234567801'), " +
                        "('Budi Santoso', 'budi@parkir.id', 'petugas', '081234567802'), " +
                        "('Siti Rahmawati', 'siti@parkir.id', 'petugas', '081234567803')"
                );

                totalBaru += st.executeUpdate(
                        "INSERT IGNORE INTO tbl_member (nama, email, mobil, plat_nomor) VALUES " +
                        "('Andi Wijaya', 'andi@gmail.com', 'Toyota Avanza', 'B 1234 ABC'), " +
                        "('Dewi Lestari', 'dewi@gmail.com', 'Honda Civic', 'D 5678 DEF'), " +
                        "('Rizky Pratama', 'rizky@gmail.com', 'Mitsubishi Xpander', 'B 9012 GHI'), " +
                        "('Nadia Putri', 'nadia@gmail.com', 'Suzuki Ertiga', 'L 3456 JKL')"
                );

                // Cari ID member secara dinamis agar aman terhadap nilai AUTO_INCREMENT
                Integer idAndi = cariIdMemberByPlat(conn, "B 1234 ABC");
                Integer idDewi = cariIdMemberByPlat(conn, "D 5678 DEF");

                totalBaru += insertSeedTransaksi(conn,
                        "TKT-260001", "B 4411 KLM", "Toyota Innova",
                        "NOW() - INTERVAL 1 DAY - INTERVAL 4 HOUR",
                        "NOW() - INTERVAL 1 DAY", 14000, null);
                totalBaru += insertSeedTransaksi(conn,
                        "TKT-260002", "B 7722 NOP", "Honda Brio",
                        "NOW() - INTERVAL 3 HOUR",
                        "NOW() - INTERVAL 1 HOUR", 8000, null);
                totalBaru += insertSeedTransaksi(conn,
                        "TKT-260003", "F 3388 QRS", "Daihatsu Sigra",
                        "NOW() - INTERVAL 5 HOUR",
                        "NOW() - INTERVAL 2 HOUR", 11000, null);
                totalBaru += insertSeedTransaksi(conn,
                        "TKT-260004", "B 1234 ABC", "Toyota Avanza",
                        "NOW() - INTERVAL 4 HOUR",
                        "NOW() - INTERVAL 1 HOUR", 0, idAndi);
                totalBaru += insertSeedTransaksi(conn,
                        "TKT-260005", "B 8899 TUV", "Honda HR-V",
                        "NOW() - INTERVAL 2 HOUR - INTERVAL 15 MINUTE",
                        null, 0, null);
                totalBaru += insertSeedTransaksi(conn,
                        "TKT-260006", "D 5678 DEF", "Honda Civic",
                        "NOW() - INTERVAL 1 HOUR - INTERVAL 20 MINUTE",
                        null, 0, idDewi);
                totalBaru += insertSeedTransaksi(conn,
                        "TKT-260007", "B 6120 WXY", "Wuling Air EV",
                        "NOW() - INTERVAL 35 MINUTE",
                        null, 0, null);
            }
            return totalBaru;
        }
    }

    private static boolean semuaTabelKosong(Connection conn) throws SQLException {
        return jumlahBaris(conn, "tbl_user") == 0
                && jumlahBaris(conn, "tbl_member") == 0
                && jumlahBaris(conn, "tbl_transaksi") == 0;
    }

    private static int jumlahBaris(Connection conn, String tabel) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabel)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static Integer cariIdMemberByPlat(Connection conn, String plat) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM tbl_member WHERE plat_nomor = ?")) {
            ps.setString(1, plat);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("id") : null;
            }
        }
    }

    private static int insertSeedTransaksi(Connection conn, String noTiket, String plat, String mobil,
                                           String exprMasuk, String exprKeluar, int pembayaran,
                                           Integer idMember) throws SQLException {
        String keluarSql = exprKeluar == null ? "NULL" : exprKeluar;
        String sql = "INSERT IGNORE INTO tbl_transaksi "
                + "(no_tiket, plat_no, mobil, masuk_parkir, keluar_parkir, pembayaran, id_member) "
                + "VALUES (?, ?, ?, " + exprMasuk + ", " + keluarSql + ", ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, noTiket);
            ps.setString(2, plat);
            ps.setString(3, mobil);
            ps.setInt(4, pembayaran);
            if (idMember == null) {
                ps.setNull(5, java.sql.Types.INTEGER);
            } else {
                ps.setInt(5, idMember);
            }
            return ps.executeUpdate();
        }
    }

    /** Entry point mandiri bila ingin menjalankan inisialisasi + seed langsung lewat CLI. */
    public static void main(String[] args) {
        try {
            DB.siapkanTabel(SKEMA_PARKIR);
            pastikanKolomPembayaran();
            int n = seedData(false);
            int fixed = perbaikiPembayaran();
            System.out.println("[KoneksiParkir] Skema siap, seed: " + n + " baris baru, backfill pembayaran: " + fixed + " baris.");
        } catch (SQLException e) {
            System.err.println("[KoneksiParkir] Gagal inisialisasi/seed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
