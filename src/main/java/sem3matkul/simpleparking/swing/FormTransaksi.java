package sem3matkul.simpleparking.swing;

import sem3matkul.simpleparking.handlers.MemberHandler;
import sem3matkul.simpleparking.handlers.TransaksiHandler;
import sem3matkul.simpleparking.models.Member;
import sem3matkul.simpleparking.models.Transaksi;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FormTransaksi extends FormCrud<Transaksi> {

    private static final DateTimeFormatter FORMAT_TIKET = DateTimeFormatter.ofPattern("yyMMddHHmmss");
    private static final Member BUKAN_MEMBER = new Member() {
        @Override
        public String toString() {
            return "Bukan member";
        }
    };

    private final JTextField txtNoTiket = new JTextField(28);
    private final JTextField txtPlat = new JTextField(28);
    private final JTextField txtMobil = new JTextField(28);
    private final JTextField txtMasuk = new JTextField(28);
    private final JTextField txtKeluar = new JTextField(28);
    private final JTextField txtPembayaran = new JTextField(22);
    private final JButton btnHitung = new JButton("Hitung");
    private final JComboBox<Member> cmbMember = new JComboBox<>();

    private final TransaksiHandler handler = new TransaksiHandler();
    private final MemberHandler memberHandler = new MemberHandler();

    public FormTransaksi() {
        this(() -> { });
    }

    public FormTransaksi(Runnable setelahUbah) {
        super("Transaksi",
                new String[]{"ID", "No Tiket", "Plat No", "Mobil", "Masuk", "Keluar", "Pembayaran", "ID Member"},
                setelahUbah);

        JPanel panelBayar = new JPanel(new BorderLayout(6, 0));
        panelBayar.add(txtPembayaran, BorderLayout.CENTER);
        panelBayar.add(btnHitung, BorderLayout.EAST);

        tambahBaris("No Tiket", txtNoTiket);
        tambahBaris("Plat No", txtPlat);
        tambahBaris("Mobil", txtMobil);
        tambahBaris("Masuk (yyyy-MM-dd HH:mm)", txtMasuk);
        tambahBaris("Keluar (kosong = masih parkir)", txtKeluar);
        tambahBaris("Member (Rp 0)", cmbMember);
        tambahBaris("Pembayaran (Rp)", panelBayar);

        cmbMember.addActionListener(e -> perbaruiStatusPembayaran());
        btnHitung.addActionListener(e -> hitungTarifOtomatis());

        muatMember();
        selesaikan();

        // Member bisa berubah dari Form Member saat jendela ini masih terbuka.
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                muatMember();
            }
        });
    }

    private void perbaruiStatusPembayaran() {
        Member m = (Member) cmbMember.getSelectedItem();
        boolean adalahMember = m != null && m != BUKAN_MEMBER;
        txtPembayaran.setEnabled(!adalahMember);
        btnHitung.setEnabled(!adalahMember);
        if (adalahMember) {
            txtPembayaran.setText("0");
            if (txtPlat.getText().trim().isEmpty()) {
                txtPlat.setText(m.plat_no);
            }
            if (txtMobil.getText().trim().isEmpty()) {
                txtMobil.setText(m.mobil);
            }
        }
    }

    private void hitungTarifOtomatis() {
        Member m = (Member) cmbMember.getSelectedItem();
        if (m != null && m != BUKAN_MEMBER) {
            txtPembayaran.setText("0");
            return;
        }
        try {
            LocalDateTime masuk = bacaWaktu("Waktu masuk", wajib("Waktu masuk", txtMasuk));
            String teksKeluar = txtKeluar.getText().trim();
            LocalDateTime keluar = teksKeluar.isEmpty() ? LocalDateTime.now() : bacaWaktu("Waktu keluar", teksKeluar);
            if (keluar.isBefore(masuk)) {
                throw new IllegalArgumentException("Waktu keluar tidak boleh sebelum waktu masuk.");
            }
            txtPembayaran.setText(String.valueOf(Transaksi.hitungTarif(masuk, keluar, null)));
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void muatMember() {
        Member dipilih = (Member) cmbMember.getSelectedItem();
        cmbMember.removeAllItems();
        cmbMember.addItem(BUKAN_MEMBER);
        try {
            for (Member m : memberHandler.semua()) {
                cmbMember.addItem(m);
            }
        } catch (SQLException ex) {
            Logger.getLogger(FormTransaksi.class.getName()).log(Level.WARNING, "Gagal memuat daftar member", ex);
        }
        pilihMember(dipilih == null ? null : dipilih.id);
    }

    private void pilihMember(Integer id) {
        cmbMember.setSelectedIndex(0);
        for (int i = 1; id != null && i < cmbMember.getItemCount(); i++) {
            if (cmbMember.getItemAt(i).id == id) {
                cmbMember.setSelectedIndex(i);
            }
        }
        perbaruiStatusPembayaran();
    }

    @Override
    protected List<Transaksi> muat() throws SQLException {
        return handler.semua();
    }

    @Override
    protected Object[] keBaris(Transaksi t) {
        return new Object[]{t.id, t.no_tiket, t.plat_no, t.mobil, t.masukTeks(), t.keluarTeks(),
                t.pembayaranTeks(), t.memberTeks()};
    }

    @Override
    protected void isiForm(Transaksi t) {
        txtNoTiket.setText(t.no_tiket);
        txtPlat.setText(t.plat_no);
        txtMobil.setText(t.mobil);
        txtMasuk.setText(t.masukTeks());
        txtKeluar.setText(t.keluar_parkir == null ? "" : t.keluarTeks());
        pilihMember(t.id_member);
        txtPembayaran.setText(String.valueOf(t.id_member != null ? 0 : t.pembayaran));
    }

    @Override
    protected void bersihForm() {
        LocalDateTime sekarang = LocalDateTime.now();
        txtNoTiket.setText("TKT-" + sekarang.format(FORMAT_TIKET));
        txtPlat.setText("");
        txtMobil.setText("");
        txtMasuk.setText(sekarang.format(Transaksi.FORMAT_WAKTU));
        txtKeluar.setText("");
        txtPembayaran.setText("0");
        pilihMember(null);
    }

    @Override
    protected Transaksi bacaForm() {
        String noTiket = wajib("No Tiket", txtNoTiket);
        String plat = wajib("Plat No", txtPlat).toUpperCase();
        String mobil = wajib("Mobil", txtMobil);
        LocalDateTime masuk = bacaWaktu("Waktu masuk", wajib("Waktu masuk", txtMasuk));
        String teksKeluar = txtKeluar.getText().trim();
        LocalDateTime keluar = teksKeluar.isEmpty() ? null : bacaWaktu("Waktu keluar", teksKeluar);
        if (keluar != null && keluar.isBefore(masuk)) {
            throw new IllegalArgumentException("Waktu keluar tidak boleh sebelum waktu masuk.");
        }
        Member member = (Member) cmbMember.getSelectedItem();
        Integer idMember = member == null || member == BUKAN_MEMBER ? null : member.id;
        int pembayaran = 0;
        if (idMember == null) {
            String teksBayar = txtPembayaran.getText().trim();
            if (!teksBayar.isEmpty()) {
                try {
                    pembayaran = Integer.parseInt(teksBayar);
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Pembayaran harus berupa angka bulat (Rp).");
                }
                if (pembayaran < 0) {
                    throw new IllegalArgumentException("Pembayaran tidak boleh negatif.");
                }
            }
            // Non-member yang sudah keluar tidak boleh Rp 0 -> hitung tarif otomatis bila masih 0/kosong
            if (keluar != null && pembayaran == 0) {
                pembayaran = Transaksi.hitungTarif(masuk, keluar, null);
            }
        }
        return new Transaksi(noTiket, plat, mobil, masuk, keluar, pembayaran, idMember);
    }

    private static LocalDateTime bacaWaktu(String label, String teks) {
        try {
            return LocalDateTime.parse(teks, Transaksi.FORMAT_WAKTU);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(label + " harus berformat yyyy-MM-dd HH:mm.");
        }
    }

    @Override
    protected int tambah(Transaksi baru) throws SQLException {
        return handler.tambah(baru);
    }

    @Override
    protected int ubah(Transaksi lama, Transaksi baru) throws SQLException {
        baru.id = lama.id;
        return handler.ubah(baru);
    }

    @Override
    protected int hapus(Transaksi t) throws SQLException {
        return handler.hapus(t.id);
    }
}
