package sem3matkul.pertemuan10.swing;

import sem3matkul.pertemuan10.dao.BukuDAO;
import sem3matkul.pertemuan10.model.Buku;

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

/** Tugas Mandiri Pertemuan 10: input data ke tabel buku. */
public class FormBuku extends JFrame {

    private final JTextField txtNama = new JTextField(28);
    private final JTextField txtPenulis = new JTextField(28);
    private final JTextField txtTipe = new JTextField(28);
    private final JTextField txtGenre = new JTextField(28);
    private final JTextField txtStok = new JTextField(8);

    private final JButton btnSimpan = new JButton("Simpan");
    private final JButton btnReset = new JButton("Reset");
    private final JButton btnKeluar = new JButton("Keluar");

    private final Runnable setelahSimpan;

    public FormBuku() {
        this(() -> { });
    }

    /** @param setelahSimpan dipanggil setelah data berhasil tersimpan */
    public FormBuku(Runnable setelahSimpan) {
        this.setelahSimpan = setelahSimpan;
        initComponents();
        bersihText();
    }

    private void initComponents() {
        setTitle("Form Buku");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JLabel judul = new JLabel("Data Buku");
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

        tambahBaris(form, c, 1, "Judul", txtNama);
        tambahBaris(form, c, 2, "Penulis", txtPenulis);
        tambahBaris(form, c, 3, "Tipe", txtTipe);
        tambahBaris(form, c, 4, "Genre", txtGenre);
        tambahBaris(form, c, 5, "Stok", txtStok);

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        tombol.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 16));
        tombol.add(btnSimpan);
        tombol.add(btnReset);
        tombol.add(btnKeluar);

        btnSimpan.addActionListener(e -> simpan());
        btnReset.addActionListener(e -> btnResetAction());
        btnKeluar.addActionListener(e -> dispose());

        KeyAdapter enterCekJudul = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                checkJudul(e);
            }
        };

        txtNama.addKeyListener(enterCekJudul);
        txtPenulis.addKeyListener(enterCekJudul);

        BukuDAO lastData = new BukuDAO();

        pasangSaran(txtNama, lastData::daftarJudul);
        pasangSaran(txtPenulis, lastData::daftarPenulis);

        add(form, BorderLayout.CENTER);
        add(tombol, BorderLayout.SOUTH);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }

    private void tambahBaris(JPanel form, GridBagConstraints c, int baris, String label, JComponent isian) {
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
    }

    public void bersihText() {
        txtNama.setText("");
        txtPenulis.setText("");
        txtTipe.setText("");
        txtGenre.setText("");
        txtStok.setText("");
    }

    public void aktif(boolean kondisi) {
        txtNama.setEnabled(kondisi);
        txtPenulis.setEnabled(kondisi);
        txtTipe.setEnabled(kondisi);
        txtGenre.setEnabled(kondisi);
        txtStok.setEnabled(kondisi);
    }

    private void btnResetAction() {
        bersihText();
        txtNama.setEnabled(true);
        txtNama.requestFocus();
        btnSimpan.setText("Simpan");
        btnKeluar.setText("Keluar");
        aktif(true);
    }

    private void peringatan(String pesan) {
        showMessageDialog(this, pesan, "Validasi", WARNING_MESSAGE);
    }

    private void simpan() {
        String nama = txtNama.getText().trim();
        String penulis = txtPenulis.getText().trim();
        String tipe = txtTipe.getText().trim();
        String genre = txtGenre.getText().trim();
        String stokTeks = txtStok.getText().trim();

        if (nama.isEmpty() || penulis.isEmpty()) {
            peringatan("Judul dan Penulis wajib diisi.");
            return;
        }
        if (!stokTeks.matches("\\d{1,6}")) {
            peringatan("Stok harus berupa angka 0 atau lebih.");
            return;
        }

        try {
            BukuDAO dao = new BukuDAO();
            if (dao.cariByJudulPenulis(nama, penulis)) {
                int n = dao.update(new Buku(nama, penulis, tipe, genre, Integer.parseInt(stokTeks)));
                showMessageDialog(this, "Buku "+ nama +" berhasil diedit ke Database: " + n);
                setelahSimpan.run();
                return;
            }
            int n = dao.tambah(new Buku(nama, penulis, tipe, genre, Integer.parseInt(stokTeks)));
            showMessageDialog(this, "Buku berhasil disimpan ke Database: " + n);
            bersihText();
            setelahSimpan.run();
        } catch (SQLException ex) {
            Logger.getLogger(FormBuku.class.getName()).log(Level.SEVERE, null, ex);
            showMessageDialog(this, "Gagal menyimpan: " + ex.getMessage(),
                    "Kesalahan Database", ERROR_MESSAGE);
        }
    }

    private boolean judulSudahAda(String judul, String penulis) throws SQLException {
        BukuDAO dao = new BukuDAO();

        if (dao.cariByJudulPenulis(judul, penulis)) {
            return true;
        }
        return false;
    }

    public void tampilkanDataBuku(List<Buku> listBuku) {
        for (Buku b: listBuku){
            txtTipe.setText(b.getTipe());
            txtGenre.setText(b.getGenre());
            txtStok.setText(String.valueOf(b.getStok()));
        }
    }

    // Check Judul dan penulis buku tidak boleh kosong di form
    private void checkJudul(KeyEvent evt){
        BukuDAO listData = new BukuDAO();
        String getJudul = txtNama.getText();
        String getPenulis = txtPenulis.getText();
        if (evt.getKeyCode() == KeyEvent.VK_ENTER){
            if (getJudul.isEmpty()){
                showMessageDialog(null, "Judul Tidak Boleh Kosong");
            }
            if (getPenulis.isEmpty()){
                showMessageDialog(null, "Penulis Tidak Boleh Kosong");
            }
            else {
                try {
                    if (judulSudahAda(getJudul, getPenulis)){
                        tampilkanDataBuku(listData.ambilByJudulPenulis(getJudul, getPenulis));
                        txtNama.setEnabled(false);
                        txtPenulis.setEnabled(false);
                        btnSimpan.setText("Update");
                        btnKeluar.setText("Hapus");
                    }
                } catch (SQLException err){
                    Logger.getLogger(FormBuku.class.getName()).log(Level.SEVERE, null, err);
                }
            }
        }
    }

    private void pasangSaran(JTextField field, Callable<List<String>> sumber) {
        DefaultListModel<String> model = new DefaultListModel<>();
        JList<String> list = new JList<>(model);
        JPopupMenu popup = new JPopupMenu();
        popup.setFocusable(false);                 // penting: biar fokus tetap di field
        popup.add(new JScrollPane(list));

        List<String> semua = new ArrayList<>();

        Runnable saring = () -> {
            model.clear();
            String ketik = field.getText().toLowerCase();
            for (String s : semua) {
                if (s.toLowerCase().contains(ketik)) model.addElement(s);
            }
            if (model.isEmpty()) { popup.setVisible(false); return; }
            list.setVisibleRowCount(Math.min(model.size(), 6));
            popup.setPopupSize(field.getWidth(), list.getPreferredScrollableViewportSize().height + 4);
            if (field.isShowing()) popup.show(field, 0, field.getHeight());
        };

        // 1) saat fokus → ambil data dari DB lalu tampilkan
        field.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                try {
                    semua.clear();
                    semua.addAll(sumber.call());
                    saring.run();
                } catch (Exception ex) {
                    Logger.getLogger(FormBuku.class.getName()).log(Level.SEVERE, null, ex);
                }
            }
            @Override public void focusLost(FocusEvent e) {
                popup.setVisible(false);
            }
        });

        // 2) saat mengetik → saring ulang
        field.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { if (field.hasFocus()) SwingUtilities.invokeLater(saring); }
            public void removeUpdate(DocumentEvent e)  { if (field.hasFocus()) SwingUtilities.invokeLater(saring); }
            public void changedUpdate(DocumentEvent e) { }
        });

        // 3) klik salah satu item → isi ke field
        list.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                int i = list.locationToIndex(e.getPoint());
                if (i >= 0) {
                    field.setText(model.get(i));
                    popup.setVisible(false);
                }
            }
        });
    }

}
