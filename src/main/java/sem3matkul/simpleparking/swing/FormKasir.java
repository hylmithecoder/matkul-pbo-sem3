package sem3matkul.simpleparking.swing;

import sem3matkul.simpleparking.handlers.TransaksiHandler;
import sem3matkul.simpleparking.models.Transaksi;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Form kasir: menampilkan kendaraan yang sudah masuk tetapi belum keluar.
 * Kendaraan masuk dicatat dari {@link FormTransaksi}; di sini memproses keluar sekaligus pembayaran.
 */
public class FormKasir extends JFrame {

    private final JTextField txtCari = new JTextField(24);
    private final JLabel lblJumlah = new JLabel();
    private final JButton btnKeluarkan = new JButton("Proses Keluar");
    private final DefaultTableModel modelTabel = new DefaultTableModel(
            new String[]{"ID", "No Tiket", "Plat No", "Mobil", "Masuk", "Lama Parkir", "Estimasi Bayar", "ID Member"},
            0) {
        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    };
    private final JTable tabel = new JTable(modelTabel);

    private final TransaksiHandler handler = new TransaksiHandler();
    private final Runnable setelahUbah;
    private List<Transaksi> masihParkir = List.of();
    private List<Transaksi> tampil = List.of();

    public FormKasir() {
        this(() -> { });
    }

    /** @param setelahUbah dipanggil setelah kendaraan berhasil diproses keluar */
    public FormKasir(Runnable setelahUbah) {
        this.setelahUbah = setelahUbah;
        setTitle("Form Kasir");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JLabel judul = new JLabel("Kasir - Kendaraan Masih Parkir");
        judul.setFont(judul.getFont().deriveFont(Font.BOLD, 20f));

        JPanel cari = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        cari.add(new JLabel("Cari No Tiket / Plat"));
        cari.add(txtCari);
        cari.add(lblJumlah);

        JPanel atas = new JPanel(new BorderLayout(0, 14));
        atas.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));
        atas.add(judul, BorderLayout.NORTH);
        atas.add(cari, BorderLayout.CENTER);

        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.getColumnModel().getColumn(0).setMaxWidth(60);
        tabel.setPreferredScrollableViewportSize(new Dimension(920, 240));
        tabel.getSelectionModel().addListSelectionListener(
                e -> btnKeluarkan.setEnabled(tabel.getSelectedRow() >= 0));
        JScrollPane panelTabel = new JScrollPane(tabel);
        panelTabel.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));

        JButton btnMuatUlang = new JButton("Muat Ulang");
        JButton btnTutup = new JButton("Tutup");
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        tombol.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 16));
        tombol.add(btnKeluarkan);
        tombol.add(btnMuatUlang);
        tombol.add(btnTutup);

        btnKeluarkan.setEnabled(false);
        btnKeluarkan.addActionListener(e -> prosesKeluar());
        btnMuatUlang.addActionListener(e -> muatUlang());
        btnTutup.addActionListener(e -> dispose());
        txtCari.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                tampilkan();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                tampilkan();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                tampilkan();
            }
        });

        add(atas, BorderLayout.NORTH);
        add(panelTabel, BorderLayout.CENTER);
        add(tombol, BorderLayout.SOUTH);

        muatUlang();
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);

        // Kendaraan baru bisa masuk dari Form Transaksi saat jendela ini masih terbuka.
        // Dialog milik form ini sendiri tidak perlu memicu muat ulang.
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                if (!(e.getOppositeWindow() instanceof JDialog)) {
                    muatUlang();
                }
            }
        });
    }

    private void muatUlang() {
        try {
            masihParkir = handler.masihParkir();
            tampilkan();
        } catch (SQLException ex) {
            tampilkanError(ex);
        }
    }

    private void tampilkan() {
        int baris = tabel.getSelectedRow();
        int idDipilih = baris < 0 ? -1 : tampil.get(baris).id;
        String kunci = txtCari.getText().trim().toLowerCase();
        LocalDateTime sekarang = LocalDateTime.now();

        tampil = masihParkir.stream()
                .filter(t -> t.no_tiket.toLowerCase().contains(kunci) || t.plat_no.toLowerCase().contains(kunci))
                .toList();
        modelTabel.setRowCount(0);
        for (Transaksi t : tampil) {
            int tarif = Transaksi.hitungTarif(t.masuk_parkir, sekarang, t.id_member);
            modelTabel.addRow(new Object[]{t.id, t.no_tiket, t.plat_no, t.mobil, t.masukTeks(),
                    lamaParkir(t.masuk_parkir, sekarang), Transaksi.formatRupiah(tarif), t.memberTeks()});
            if (t.id == idDipilih) {
                int terakhir = modelTabel.getRowCount() - 1;
                tabel.setRowSelectionInterval(terakhir, terakhir);
            }
        }
        lblJumlah.setText(tampil.size() + " kendaraan");
    }

    private void prosesKeluar() {
        Transaksi t = tampil.get(tabel.getSelectedRow());
        LocalDateTime keluar = LocalDateTime.now().withNano(0);
        if (keluar.isBefore(t.masuk_parkir)) {
            JOptionPane.showMessageDialog(this,
                    "Waktu masuk tiket ini melebihi waktu sekarang. Perbaiki dulu di Form Transaksi.",
                    "Validasi", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int pembayaran = Transaksi.hitungTarif(t.masuk_parkir, keluar, t.id_member);
        String pesan = "No Tiket: " + t.no_tiket
                + "\nPlat No: " + t.plat_no
                + "\nMasuk: " + t.masukTeks()
                + "\nKeluar: " + keluar.format(Transaksi.FORMAT_WAKTU)
                + "\nLama parkir: " + lamaParkir(t.masuk_parkir, keluar)
                + "\nPembayaran: " + Transaksi.formatRupiah(pembayaran)
                + (t.id_member != null ? " (Member)" : "")
                + "\n\nProses kendaraan ini keluar?";
        if (JOptionPane.showConfirmDialog(this, pesan, "Konfirmasi Keluar",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            int n = handler.keluarkan(t.id, keluar, pembayaran);
            txtCari.setText("");
            muatUlang();
            setelahUbah.run();
            JOptionPane.showMessageDialog(this, n == 0
                    ? "Tiket ini sudah diproses keluar atau sudah dihapus."
                    : "Kendaraan " + t.plat_no + " berhasil keluar (" + Transaksi.formatRupiah(pembayaran) + ").");
        } catch (SQLException ex) {
            tampilkanError(ex);
        }
    }

    private static String lamaParkir(LocalDateTime masuk, LocalDateTime sampai) {
        long menit = Math.max(0, Duration.between(masuk, sampai).toMinutes());
        return menit / 60 + " jam " + menit % 60 + " menit";
    }

    private void tampilkanError(SQLException ex) {
        Logger.getLogger(FormKasir.class.getName()).log(Level.SEVERE, null, ex);
        JOptionPane.showMessageDialog(this, "Gagal mengakses database: " + ex.getMessage(),
                "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
    }
}
