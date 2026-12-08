package sem3matkul.simpleparking.models;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class Transaksi {
    public static final DateTimeFormatter FORMAT_WAKTU = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    public static final int TARIF_JAM_PERTAMA = 5000;
    public static final int TARIF_JAM_BERIKUTNYA = 2000;

    public int id;
    public String no_tiket, plat_no, mobil;
    public LocalDateTime masuk_parkir = LocalDateTime.now(), keluar_parkir;
    public int pembayaran;
    /** null berarti kendaraan bukan milik member. */
    public Integer id_member;

    public Transaksi() {
    }

    /** Untuk data baru tanpa pembayaran eksplisit (default 0). */
    public Transaksi(String no_tiket, String plat_no, String mobil, LocalDateTime masuk_parkir,
                     LocalDateTime keluar_parkir, Integer id_member) {
        this(no_tiket, plat_no, mobil, masuk_parkir, keluar_parkir, 0, id_member);
    }

    /** Untuk data baru dengan nominal pembayaran. */
    public Transaksi(String no_tiket, String plat_no, String mobil, LocalDateTime masuk_parkir,
                     LocalDateTime keluar_parkir, int pembayaran, Integer id_member) {
        this.no_tiket = no_tiket;
        this.plat_no = plat_no;
        this.mobil = mobil;
        this.masuk_parkir = masuk_parkir;
        this.keluar_parkir = keluar_parkir;
        this.id_member = id_member;
        this.pembayaran = id_member != null ? 0 : Math.max(0, pembayaran);
    }

    /** Untuk data yang dibaca dari database (kompatibilitas lama). */
    public Transaksi(int id, String no_tiket, String plat_no, String mobil, LocalDateTime masuk_parkir,
                     LocalDateTime keluar_parkir, Integer id_member) {
        this(id, no_tiket, plat_no, mobil, masuk_parkir, keluar_parkir, 0, id_member);
    }

    /** Untuk data yang dibaca dari database lengkap dengan pembayaran. */
    public Transaksi(int id, String no_tiket, String plat_no, String mobil, LocalDateTime masuk_parkir,
                     LocalDateTime keluar_parkir, int pembayaran, Integer id_member) {
        this(no_tiket, plat_no, mobil, masuk_parkir, keluar_parkir, pembayaran, id_member);
        this.id = id;
    }

    /**
     * Menghitung tarif parkir otomatis:
     * - Member: gratis (Rp 0)
     * - Non-member: Rp 5.000 jam pertama + Rp 3.000 per jam berikutnya (dibulatkan ke atas).
     */
    public static int hitungTarif(LocalDateTime masuk, LocalDateTime keluar, Integer idMember) {
        if (masuk == null || keluar == null || keluar.isBefore(masuk) || idMember != null) {
            return 0;
        }
        long menit = Duration.between(masuk, keluar).toMinutes();
        long jam = Math.max(1, (menit + 59) / 60);
        return (int) (TARIF_JAM_PERTAMA + (jam - 1) * TARIF_JAM_BERIKUTNYA);
    }

    public static String formatRupiah(int nominal) {
        return "Rp " + String.format(Locale.forLanguageTag("id-ID"), "%,d", nominal);
    }

    public String masukTeks() {
        return masuk_parkir.format(FORMAT_WAKTU);
    }

    public String keluarTeks() {
        return keluar_parkir == null ? "Masih parkir" : keluar_parkir.format(FORMAT_WAKTU);
    }

    public String pembayaranTeks() {
        if (id_member != null) {
            return formatRupiah(0);
        }
        if (keluar_parkir == null && pembayaran == 0) {
            return "-";
        }
        return formatRupiah(pembayaran);
    }

    public String memberTeks() {
        return id_member == null ? "-" : String.valueOf(id_member);
    }
}
