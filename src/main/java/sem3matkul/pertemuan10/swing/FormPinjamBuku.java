package sem3matkul.pertemuan10.swing;

import sem3matkul.pertemuan10.dao.AnggotaDAO;
import sem3matkul.pertemuan10.dao.BukuDAO;
import sem3matkul.pertemuan10.dao.PinjamDAO;
import sem3matkul.pertemuan10.model.Buku;
import sem3matkul.pertemuan10.model.Pinjam;
import sem3matkul.pertemuan10.model.Anggota;

import javax.swing.*;
import javax.swing.event.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import static javax.swing.JOptionPane.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** Tugas Mandiri Pertemuan 10: input data ke tabel buku. */
public class FormPinjamBuku extends JFrame {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final JTextField txtTglPinjam = new JTextField(28);
    private final JTextField txtKodeAnggota = new JTextField(28);
    private final JLabel labelNamaAnggota = new JLabel("");
    private final JComboBox<String> cmdBuku = new JComboBox<>();
    private final JTextField txtTglKembali = new JTextField(28);

    // private final JTextField txtNama = new JTextField(28); // As buku
    // private final JTextField txtPenulis = new JTextField(28);
    // private final JTextField txtTipe = new JTextField(28);
    // private final JTextField txtGenre = new JTextField(28);
    // private final JTextField txtStok = new JTextField(8);

    private final JButton btnBaru = new JButton("Baru");
    private final JButton btnSimpan = new JButton("Simpan");
    private final JButton btnReset = new JButton("Batal");
    private final JButton btnKeluar = new JButton("Keluar");

    private final Runnable setelahSimpan;

    public FormPinjamBuku() {
        this(() -> { });
    }

    /** @param setelahSimpan dipanggil setelah data berhasil tersimpan */
    public FormPinjamBuku(Runnable setelahSimpan) {
        this.setelahSimpan = setelahSimpan;
        initComponents();
        bersihText();
    }

    private void initComponents() {
        setTitle("Form Pinjam Buku");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JLabel judul = new JLabel("Peminjaman Buku");
        judul.setFont(judul.getFont().deriveFont(Font.BOLD, 20f));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints c = new GridBagConstraints();

        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 16, 0);
        form.add(judul, c);
        c.gridwidth = 1;
        c.insets = new Insets(6, 6, 6, 6);

        tambahBaris(form, c, 1, "Tgl Pinjam", txtTglPinjam);
        tambahBaris(form, c, 2, "Kode Anggota", txtKodeAnggota, labelNamaAnggota);
        tambahBaris(form, c, 3, "Buku", cmdBuku);
        tambahBaris(form, c, 4, "Tgl Kembali", txtTglKembali);
        // tambahBaris(form, c, 5, "Stok", txtStok);

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        tombol.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 16));
        tombol.add(btnBaru);
        tombol.add(btnSimpan);
        tombol.add(btnReset);
        tombol.add(btnKeluar);

        btnSimpan.addActionListener(e -> simpan());
        btnReset.addActionListener(e -> btnResetAction());
        btnKeluar.addActionListener(e -> dispose());
        btnBaru.addActionListener(e -> baruEvent());

        setBukuComboBox();

        // txtKodeAnggota.addActionListener(e -> {
        //     String nama = /* ambil dari DAO berdasarkan txtKodeAnggota.getText() */;
        //     labelNamaAnggota.setText(nama != null ? nama : "Anggota tidak ditemukan");
        // });

        KeyAdapter enterCekNamaAnggota = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                checkAnggota(e);
            }
        };

        txtKodeAnggota.addKeyListener(enterCekNamaAnggota);

        add(form, BorderLayout.CENTER);
        add(tombol, BorderLayout.SOUTH);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }

    private void tambahBaris(JPanel form, GridBagConstraints c, int baris, String label, JComponent isian) {
        tambahBaris(form, c, baris, label, isian, null);
    }

    private void tambahBaris(JPanel form, GridBagConstraints c, int baris, String label, JComponent isian, JComponent kanan) {
        c.gridy = baris;

        c.gridx = 0;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.EAST;
        form.add(new JLabel(label), c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        form.add(isian, c);

        if (kanan != null) {
            c.gridx = 2;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            c.anchor = GridBagConstraints.WEST;
            form.add(kanan, c);
        }
    }

    private void bersihText() {
        txtKodeAnggota.setText("");
        cmdBuku.setSelectedIndex(-1);
        labelNamaAnggota.setText("");
        txtTglPinjam.setText(LocalDate.now().format(FMT));
        txtTglKembali.setText(LocalDate.now().plusDays(7).format(FMT));
    }

    private void aktif(boolean kondisi) {
        txtKodeAnggota.setEnabled(kondisi);
        txtTglPinjam.setEnabled(kondisi);
        cmdBuku.setEnabled(kondisi);
    }

    private void baruEvent(){
        bersihText();
        aktif(true);
    }

    private void btnResetAction() {
        bersihText();
        btnSimpan.setText("Simpan");
        btnKeluar.setText("Keluar");
        aktif(true);
    }

    private void peringatan(String pesan) {
        showMessageDialog(this, pesan, "Validasi", WARNING_MESSAGE);
    }

    private void simpan() {
        // Form pinjam
        LocalDate tglPinjam;
        LocalDate tglKembali;
        try {
            tglPinjam  = LocalDate.parse(txtTglPinjam.getText().trim(), FMT);
            tglKembali = LocalDate.parse(txtTglKembali.getText().trim(), FMT);
        } catch (DateTimeParseException ex) {
            peringatan("Format tanggal harus dd-MM-yyyy, contoh 23-11-2026");
            return;
        }
        // String tglPinjam = txtTglPinjam.getText().trim();
        String kodeAng = txtKodeAnggota.getText().trim();
        Object selectedItem = cmdBuku.getSelectedItem();
        String buku = selectedItem.toString();
        String[] kodeBuku = buku.split(" - ");
        // String tglKembali = txtTglKembali.getText().trim();

        if (tglKembali.isBefore(tglPinjam)) {
            peringatan("Tanggal kembali tidak boleh sebelum tanggal pinjam.");
            return;
        }

        if (kodeAng.isEmpty()) {
            peringatan("Kode Anggota wajib diisi.");
            return;
        }
        // if (!stokTeks.matches("\\d{1,6}")) {
        //     peringatan("Stok harus berupa angka 0 atau lebih.");
        //     return;
        // }

        try {
            PinjamDAO dao = new PinjamDAO();
            if (dao.cariByJudulPenulis(kodeAng)) {
                int n = dao.update(new Pinjam(kodeAng, Integer.valueOf(kodeBuku[0]), tglPinjam, tglKembali));
                showMessageDialog(this, "Buku yang dipinjam berhasil di edit "+ kodeBuku[1] +" ke Database: " + n);
                setelahSimpan.run();
                return;
            }
            int n = dao.tambah(new Pinjam(kodeAng, Integer.valueOf(kodeBuku[0]), tglPinjam, tglKembali));
            showMessageDialog(this, "Buku berhasil dipinjam "+ buku +" ke Database: " + n);
            bersihText();
            setelahSimpan.run();
        } catch (SQLException ex) {
            Logger.getLogger(FormPinjamBuku.class.getName()).log(Level.SEVERE, null, ex);
            showMessageDialog(this, "Gagal menyimpan: " + ex.getMessage(),
                    "Kesalahan Database", ERROR_MESSAGE);
        }
    }

    public void tampilkanDataPinjam(List<Pinjam> listPinjam) {
        for (Pinjam p : listPinjam) {
            txtTglPinjam.setText(p.getTanggalPinjam() != null ? p.getTanggalPinjam().format(FMT) : "");
            txtTglKembali.setText(p.getTanggalKembali() != null ? p.getTanggalKembali().format(FMT) : "");
        }
    }

    // Check kode anggota dan buku tidak boleh kosong di form
    private void checkAnggota(KeyEvent evt){
        // PinjamDAO listData = new PinjamDAO();
        AnggotaDAO anggota = new AnggotaDAO();
        String getAng = txtKodeAnggota.getText();
        if (evt.getKeyCode() == KeyEvent.VK_ENTER){
            if (getAng.isEmpty()){
                showMessageDialog(null, "Anggota Tidak Boleh Kosong");
            }
            else {
                try {
                    List<Anggota> listAnggota = new ArrayList<>();
                    if (anggota.cariById(getAng)) {
                        listAnggota = anggota.ambilById(getAng);
                        for (Anggota a : listAnggota) {
                            labelNamaAnggota.setText(a.getNama());
                        }

                        List<Pinjam> listPinjam = new PinjamDAO().ambilByAnggota(getAng);
                        if (!listPinjam.isEmpty()) {
                            aktif(false);
                            Pinjam p = listPinjam.get(0);         // peminjaman terbaru
                            pilihBukuById(p.getIdBuku());
                            tampilkanDataPinjam(listPinjam.subList(0, 1));   // isi tanggal juga
                            btnSimpan.setText("Update");
                            btnReset.setText("Hapus");
                        } else {
                            cmdBuku.setSelectedIndex(0);
                            btnSimpan.setText("Simpan");
                        }
                    } else {
                        labelNamaAnggota.setText("Anggota tidak ditemukan");
                    }
                } catch (SQLException err){
                    Logger.getLogger(FormPinjamBuku.class.getName()).log(Level.SEVERE, null, err);
                }
            }
        }
    }

    private void pilihBukuById(int idBuku) {
        String awalan = idBuku + " - ";
        for (int i = 0; i < cmdBuku.getItemCount(); i++) {
            if (cmdBuku.getItemAt(i).startsWith(awalan)) {
                cmdBuku.setSelectedIndex(i);
                return;
            }
        }
        cmdBuku.setSelectedIndex(0); // nggak ketemu → balik ke "--- Pilih Buku ---"
    }

    private void setBukuComboBox(){
        BukuDAO BukuModel = new BukuDAO();
        cmdBuku.addItem("--- Pilih Buku ---");
        try {
            List<Buku> listBuku = BukuModel.semua();
            for (Buku buku : listBuku){
                cmdBuku.addItem(buku.getId() + " - " + buku.getNama());
            }
        } catch (SQLException err){
            Logger.getLogger(FormPinjamBuku.class.getName()).log(Level.SEVERE, null, err);
        }
    }

}
