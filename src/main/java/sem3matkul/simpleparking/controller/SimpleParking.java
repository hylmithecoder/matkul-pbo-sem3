package sem3matkul.simpleparking.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.util.Duration;
import sem3matkul.pertemuan7.model.HandlerSwing;
import sem3matkul.simpleparking.handlers.MemberHandler;
import sem3matkul.simpleparking.handlers.TransaksiHandler;
import sem3matkul.simpleparking.handlers.UserHandler;
import sem3matkul.simpleparking.koneksi.KoneksiParkir;
import sem3matkul.simpleparking.models.Member;
import sem3matkul.simpleparking.models.Transaksi;
import sem3matkul.simpleparking.models.User;
import sem3matkul.simpleparking.swing.FormKasir;
import sem3matkul.simpleparking.swing.FormMember;
import sem3matkul.simpleparking.swing.FormTransaksi;
import sem3matkul.simpleparking.swing.FormUser;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Dashboard JavaFX bergaya sidebar untuk modul SimpleParking.
 * Menyediakan halaman Overview, Kasir Keluar, Transaksi, Member, dan User secara langsung,
 * serta tetap mendukung peluncuran form Java Swing praktikum.
 */
public class SimpleParking {

    private static final String SKEMA_PARKIR = "/sem3matkul/simpleparking/scheme/parkir.sql";
    private static final DateTimeFormatter FORMAT_TIKET = DateTimeFormatter.ofPattern("yyMMddHHmmss");
    private static final DateTimeFormatter FORMAT_JAM =
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy • HH:mm", Locale.forLanguageTag("id-ID"));

    private static final Member BUKAN_MEMBER = new Member() {
        @Override
        public String toString() {
            return "Bukan member";
        }
    };

    private enum Halaman {
        DASHBOARD("Dashboard Overview", "Ringkasan operasional parkir, kendaraan aktif, dan aksi cepat."),
        KASIR("Kasir Keluar", "Proses checkout kendaraan yang masih berada di area parkir."),
        TRANSAKSI("Data Transaksi", "Catat kendaraan masuk, ubah detail tiket, dan lihat riwayat transaksi."),
        MEMBER("Data Member", "Kelola pendaftaran member parkir dan nomor plat kendaraan."),
        USER("Manajemen User", "Kelola akun admin dan petugas pengelola sistem parkir.");

        final String judul;
        final String subjudul;

        Halaman(String judul, String subjudul) {
            this.judul = judul;
            this.subjudul = subjudul;
        }
    }

    @FunctionalInterface
    private interface AksiDb {
        int jalankan() throws SQLException;
    }

    // Root & Navigation
    @FXML private BorderPane rootPane;
    @FXML private Button btnNavDashboard;
    @FXML private Button btnNavKasir;
    @FXML private Button btnNavTransaksi;
    @FXML private Button btnNavMember;
    @FXML private Button btnNavUser;
    @FXML private Label lblBadgeKasir;
    @FXML private Label lblBadgeTransaksi;
    @FXML private Label lblBadgeMember;
    @FXML private Label lblBadgeUser;
    @FXML private Label lblBadgeSwing;
    @FXML private Label lblSidebarDbStatus;

    // Topbar & Statusbar
    @FXML private Label lblPageTitle;
    @FXML private Label lblPageSubtitle;
    @FXML private Label lblClock;
    @FXML private Label lblStatusMessage;
    @FXML private Label lblJumlahAktif;

    // Views
    @FXML private VBox viewDashboard;
    @FXML private VBox viewKasir;
    @FXML private HBox viewTransaksi;
    @FXML private HBox viewMember;
    @FXML private HBox viewUser;

    // Dashboard Overview
    @FXML private Label lblStatParkir;
    @FXML private Label lblStatParkirSub;
    @FXML private Label lblStatHariIni;
    @FXML private Label lblStatHariIniSub;
    @FXML private Label lblStatMember;
    @FXML private Label lblStatMemberSub;
    @FXML private Label lblStatUser;
    @FXML private Label lblStatUserSub;
    @FXML private Label lblOverviewParkirCount;
    @FXML private TableView<Transaksi> tblOverviewParkir;
    @FXML private Label lblRingkasanSelesai;
    @FXML private ProgressBar pbRingkasanSelesai;
    @FXML private Label lblRingkasanMember;
    @FXML private ProgressBar pbRingkasanMember;

    // Kasir Page
    @FXML private TextField tfKasirCari;
    @FXML private Label lblKasirJumlah;
    @FXML private TableView<Transaksi> tblKasir;
    @FXML private VBox boxKasirEmpty;
    @FXML private VBox boxKasirDetail;
    @FXML private Label lblKasirPlat;
    @FXML private Label lblKasirTiket;
    @FXML private Label lblKasirMobil;
    @FXML private Label lblKasirMember;
    @FXML private Label lblKasirMasuk;
    @FXML private Label lblKasirKeluarNow;
    @FXML private Label lblKasirDurasi;
    @FXML private Button btnKasirProses;

    // Transaksi Page
    @FXML private Label lblTrxFormMode;
    @FXML private TextField tfTrxNoTiket;
    @FXML private TextField tfTrxPlat;
    @FXML private TextField tfTrxMobil;
    @FXML private TextField tfTrxMasuk;
    @FXML private TextField tfTrxKeluar;
    @FXML private ComboBox<Member> cbTrxMember;
    @FXML private Button btnTrxSimpan;
    @FXML private Button btnTrxUbah;
    @FXML private Button btnTrxHapus;
    @FXML private TextField tfTrxCari;
    @FXML private ComboBox<String> cbTrxFilterStatus;
    @FXML private TableView<Transaksi> tblTransaksi;

    // Member Page
    @FXML private Label lblMemberFormMode;
    @FXML private TextField tfMemberNama;
    @FXML private TextField tfMemberEmail;
    @FXML private TextField tfMemberMobil;
    @FXML private TextField tfMemberPlat;
    @FXML private Button btnMemberSimpan;
    @FXML private Button btnMemberUbah;
    @FXML private Button btnMemberHapus;
    @FXML private TextField tfMemberCari;
    @FXML private Label lblMemberCount;
    @FXML private TableView<Member> tblMember;

    // User Page
    @FXML private Label lblUserFormMode;
    @FXML private TextField tfUserNama;
    @FXML private TextField tfUserEmail;
    @FXML private ComboBox<String> cbUserOtoritas;
    @FXML private TextField tfUserNoHp;
    @FXML private Button btnUserSimpan;
    @FXML private Button btnUserUbah;
    @FXML private Button btnUserHapus;
    @FXML private TextField tfUserCari;
    @FXML private ComboBox<String> cbUserFilterOtoritas;
    @FXML private TableView<User> tblUser;

    // Handlers & State
    private final UserHandler userHandler = new UserHandler();
    private final MemberHandler memberHandler = new MemberHandler();
    private final TransaksiHandler transaksiHandler = new TransaksiHandler();
    private final HandlerSwing handlerSwing = new HandlerSwing(this::onStatusSwing);

    private List<User> semuaUser = List.of();
    private List<Member> semuaMember = List.of();
    private List<Transaksi> semuaTransaksi = List.of();
    private Map<Integer, Member> memberById = Map.of();

    private Transaksi trxDipilih;
    private Member memberDipilih;
    private User userDipilih;
    private boolean sedangMengisiFormTrx = false;

    private Timeline clockTimeline;

    @FXML
    public void initialize() {
        siapkanTabelOverview();
        siapkanTabelKasir();
        siapkanTabelTransaksi();
        siapkanTabelMember();
        siapkanTabelUser();
        siapkanKontrolFilterDanForm();
        mulaiJam();

        tampilkanHalaman(Halaman.DASHBOARD);
        bersihFormTransaksi();
        bersihFormMember();
        bersihFormUser();

        muatData(true);
    }

    // =========================================================================
    // SETUP TABEL & KONTROL
    // =========================================================================

    private void siapkanTabelOverview() {
        tblOverviewParkir.getColumns().add(kolom("No Tiket", (Transaksi t) -> t.no_tiket));
        tblOverviewParkir.getColumns().add(kolom("Plat No", (Transaksi t) -> t.plat_no));
        tblOverviewParkir.getColumns().add(kolom("Mobil", (Transaksi t) -> t.mobil));
        tblOverviewParkir.getColumns().add(kolom("Waktu Masuk", Transaksi::masukTeks));
        tblOverviewParkir.getColumns().add(kolom("Lama Parkir", t -> lamaParkir(t.masuk_parkir, LocalDateTime.now())));
        tblOverviewParkir.getColumns().add(kolomMemberBadge());
        tblOverviewParkir.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        // Klik ganda di Overview langsung buka Kasir dan pilih kendaraan tersebut
        tblOverviewParkir.setRowFactory(tv -> {
            TableRow<Transaksi> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    Transaksi target = row.getItem();
                    tampilkanHalaman(Halaman.KASIR);
                    tfKasirCari.setText("");
                    pilihTransaksiDiKasir(target.id);
                }
            });
            return row;
        });
    }

    private void siapkanTabelKasir() {
        tblKasir.getColumns().add(kolom("ID", (Transaksi t) -> t.id));
        tblKasir.getColumns().add(kolom("No Tiket", (Transaksi t) -> t.no_tiket));
        tblKasir.getColumns().add(kolom("Plat No", (Transaksi t) -> t.plat_no));
        tblKasir.getColumns().add(kolom("Mobil", (Transaksi t) -> t.mobil));
        tblKasir.getColumns().add(kolom("Masuk", Transaksi::masukTeks));
        tblKasir.getColumns().add(kolom("Lama Parkir", t -> lamaParkir(t.masuk_parkir, LocalDateTime.now())));
        tblKasir.getColumns().add(kolomMemberBadge());
        kunciLebarKolomId(tblKasir);
        tblKasir.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        tblKasir.getSelectionModel().selectedItemProperty().addListener(
                (obs, lama, baru) -> perbaruiPanelDetailKasir(baru));
    }

    private void siapkanTabelTransaksi() {
        tblTransaksi.getColumns().add(kolom("ID", (Transaksi t) -> t.id));
        tblTransaksi.getColumns().add(kolom("No Tiket", (Transaksi t) -> t.no_tiket));
        tblTransaksi.getColumns().add(kolom("Plat No", (Transaksi t) -> t.plat_no));
        tblTransaksi.getColumns().add(kolom("Mobil", (Transaksi t) -> t.mobil));
        tblTransaksi.getColumns().add(kolom("Masuk", Transaksi::masukTeks));
        tblTransaksi.getColumns().add(kolomKeluarBadge());
        tblTransaksi.getColumns().add(kolomMemberBadge());
        kunciLebarKolomId(tblTransaksi);
        tblTransaksi.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        tblTransaksi.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) -> {
            trxDipilih = baru;
            if (baru != null) {
                isiFormTransaksi(baru);
            }
            perbaruiStatusTombolTrx();
        });
    }

    private void siapkanTabelMember() {
        tblMember.getColumns().add(kolom("ID", (Member m) -> m.id));
        tblMember.getColumns().add(kolom("Nama", (Member m) -> m.nama));
        tblMember.getColumns().add(kolom("Email", (Member m) -> m.email == null || m.email.isBlank() ? "-" : m.email));
        tblMember.getColumns().add(kolom("Tipe Mobil", (Member m) -> m.mobil));
        tblMember.getColumns().add(kolom("Plat No", (Member m) -> m.plat_no));
        kunciLebarKolomId(tblMember);
        tblMember.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        tblMember.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) -> {
            memberDipilih = baru;
            if (baru != null) {
                isiFormMember(baru);
            }
            perbaruiStatusTombolMember();
        });
    }

    private void siapkanTabelUser() {
        tblUser.getColumns().add(kolom("ID", (User u) -> u.id));
        tblUser.getColumns().add(kolom("Nama", (User u) -> u.nama));
        tblUser.getColumns().add(kolom("Email", (User u) -> u.email));
        tblUser.getColumns().add(kolomOtoritasBadge());
        tblUser.getColumns().add(kolom("No Telp", (User u) -> u.no_hp == null || u.no_hp.isBlank() ? "-" : u.no_hp));
        kunciLebarKolomId(tblUser);
        tblUser.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        tblUser.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) -> {
            userDipilih = baru;
            if (baru != null) {
                isiFormUser(baru);
            }
            perbaruiStatusTombolUser();
        });
    }

    private void siapkanKontrolFilterDanForm() {
        cbTrxFilterStatus.setItems(FXCollections.observableArrayList("Semua", "Masih Parkir", "Sudah Keluar"));
        cbTrxFilterStatus.getSelectionModel().selectFirst();

        cbUserOtoritas.setItems(FXCollections.observableArrayList("admin", "petugas"));
        cbUserOtoritas.getSelectionModel().selectFirst();

        cbUserFilterOtoritas.setItems(FXCollections.observableArrayList("Semua", "admin", "petugas"));
        cbUserFilterOtoritas.getSelectionModel().selectFirst();

        cbTrxMember.setItems(FXCollections.observableArrayList(BUKAN_MEMBER));
        cbTrxMember.getSelectionModel().selectFirst();

        // Auto-isi plat & mobil saat memilih member pada mode tambah jika field masih kosong
        cbTrxMember.valueProperty().addListener((obs, lama, baru) -> {
            if (!sedangMengisiFormTrx && trxDipilih == null && baru != null && baru != BUKAN_MEMBER) {
                if (tfTrxPlat.getText().trim().isEmpty()) {
                    tfTrxPlat.setText(baru.plat_no);
                }
                if (tfTrxMobil.getText().trim().isEmpty()) {
                    tfTrxMobil.setText(baru.mobil);
                }
            }
        });

        tfKasirCari.textProperty().addListener((obs, o, n) -> segarkanTabelKasir());
        tfTrxCari.textProperty().addListener((obs, o, n) -> segarkanTabelTransaksi());
        cbTrxFilterStatus.valueProperty().addListener((obs, o, n) -> segarkanTabelTransaksi());
        tfMemberCari.textProperty().addListener((obs, o, n) -> segarkanTabelMember());
        tfUserCari.textProperty().addListener((obs, o, n) -> segarkanTabelUser());
        cbUserFilterOtoritas.valueProperty().addListener((obs, o, n) -> segarkanTabelUser());
    }

    private void mulaiJam() {
        perbaruiJam();
        clockTimeline = new Timeline(new KeyFrame(Duration.seconds(15), e -> {
            perbaruiJam();
            if (viewKasir.isVisible()) {
                perbaruiPanelDetailKasir(tblKasir.getSelectionModel().getSelectedItem());
                tblKasir.refresh();
            } else if (viewDashboard.isVisible()) {
                tblOverviewParkir.refresh();
            }
        }));
        clockTimeline.setCycleCount(Timeline.INDEFINITE);
        clockTimeline.play();

        // Hentikan timer saat jendela ditutup agar tidak bocor
        rootPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.windowProperty().addListener((wObs, oldWin, newWin) -> {
                    if (newWin != null) {
                        newWin.addEventHandler(WindowEvent.WINDOW_HIDDEN, e -> {
                            if (clockTimeline != null) {
                                clockTimeline.stop();
                            }
                        });
                    }
                });
            }
        });
    }

    private void perbaruiJam() {
        lblClock.setText(LocalDateTime.now().format(FORMAT_JAM));
    }

    // =========================================================================
    // NAVIGASI SIDEBAR
    // =========================================================================

    private void tampilkanHalaman(Halaman halaman) {
        setTampil(viewDashboard, halaman == Halaman.DASHBOARD);
        setTampil(viewKasir, halaman == Halaman.KASIR);
        setTampil(viewTransaksi, halaman == Halaman.TRANSAKSI);
        setTampil(viewMember, halaman == Halaman.MEMBER);
        setTampil(viewUser, halaman == Halaman.USER);

        setNavAktif(btnNavDashboard, halaman == Halaman.DASHBOARD);
        setNavAktif(btnNavKasir, halaman == Halaman.KASIR);
        setNavAktif(btnNavTransaksi, halaman == Halaman.TRANSAKSI);
        setNavAktif(btnNavMember, halaman == Halaman.MEMBER);
        setNavAktif(btnNavUser, halaman == Halaman.USER);

        lblPageTitle.setText(halaman.judul);
        lblPageSubtitle.setText(halaman.subjudul);

        if (halaman == Halaman.KASIR) {
            tblKasir.refresh();
            perbaruiPanelDetailKasir(tblKasir.getSelectionModel().getSelectedItem());
        } else if (halaman == Halaman.DASHBOARD) {
            tblOverviewParkir.refresh();
        }
    }

    private static void setTampil(Node node, boolean tampil) {
        node.setVisible(tampil);
        node.setManaged(tampil);
    }

    private static void setNavAktif(Button btn, boolean aktif) {
        btn.getStyleClass().remove("nav-btn-active");
        if (aktif) {
            btn.getStyleClass().add("nav-btn-active");
        }
    }

    @FXML
    private void handleNavDashboard() {
        tampilkanHalaman(Halaman.DASHBOARD);
    }

    @FXML
    private void handleNavKasir() {
        tampilkanHalaman(Halaman.KASIR);
    }

    @FXML
    private void handleNavTransaksi() {
        tampilkanHalaman(Halaman.TRANSAKSI);
    }

    @FXML
    private void handleNavMember() {
        tampilkanHalaman(Halaman.MEMBER);
    }

    @FXML
    private void handleNavUser() {
        tampilkanHalaman(Halaman.USER);
    }

    @FXML
    private void handleQuickMasuk() {
        tampilkanHalaman(Halaman.TRANSAKSI);
        handleResetTrx();
        Platform.runLater(() -> tfTrxPlat.requestFocus());
    }

    @FXML
    private void handleQuickMember() {
        tampilkanHalaman(Halaman.MEMBER);
        handleResetMember();
        Platform.runLater(() -> tfMemberNama.requestFocus());
    }

    @FXML
    private void handleKembaliDashboard() {
        if (rootPane.getScene() != null && rootPane.getScene().getWindow() instanceof Stage stage) {
            WindowEvent closeEvent = new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST);
            stage.fireEvent(closeEvent);
            if (!closeEvent.isConsumed()) {
                stage.close();
            }
        }
    }

    // =========================================================================
    // MUAT DATA & REFRESH DASHBOARD
    // =========================================================================

    private record DataTabel(List<User> user, List<Member> member, List<Transaksi> transaksi) {
    }

    @FXML
    private void handleMuatUlang() {
        muatData(false);
    }

    /** Query berjalan di luar JavaFX Application Thread agar UI tidak membeku. */
    private void muatData(boolean siapkanTabel) {
        lblStatusMessage.setText("⏳ Memuat data dari database...");
        CompletableFuture.supplyAsync(() -> {
            try {
                if (siapkanTabel) {
                    KoneksiParkir.DB.siapkanTabel(SKEMA_PARKIR);
                }
                return new DataTabel(userHandler.semua(), memberHandler.semua(), transaksiHandler.semua());
            } catch (SQLException e) {
                throw new IllegalStateException(e.getMessage(), e);
            }
        }).whenComplete((data, error) -> Platform.runLater(() -> {
            if (error != null) {
                Throwable cause = error.getCause() != null ? error.getCause() : error;
                lblStatusMessage.setText("❌ Database tidak bisa diakses: " + cause.getMessage());
                setSidebarDbStatus(false);
                return;
            }
            semuaUser = data.user();
            semuaMember = data.member();
            semuaTransaksi = data.transaksi();

            Map<Integer, Member> map = new HashMap<>();
            for (Member m : semuaMember) {
                map.put(m.id, m);
            }
            memberById = map;

            setSidebarDbStatus(true);
            perbaruiPilihanMemberCombo();
            segarkanSemuaTampilan();

            lblStatusMessage.setText("✅ Data dimuat: " + semuaUser.size() + " user, "
                    + semuaMember.size() + " member, " + semuaTransaksi.size() + " transaksi.");
        }));
    }

    private void setSidebarDbStatus(boolean terhubung) {
        lblSidebarDbStatus.getStyleClass().removeAll("sidebar-status-ok", "sidebar-status-err", "sidebar-status-sub");
        if (terhubung) {
            lblSidebarDbStatus.setText("● MariaDB Terhubung");
            lblSidebarDbStatus.getStyleClass().add("sidebar-status-ok");
        } else {
            lblSidebarDbStatus.setText("● Database Offline");
            lblSidebarDbStatus.getStyleClass().add("sidebar-status-err");
        }
    }

    private void segarkanSemuaTampilan() {
        List<Transaksi> aktif = transaksiMasihParkir();
        int totalTrx = semuaTransaksi.size();
        int totalParkir = aktif.size();
        int totalSelesai = totalTrx - totalParkir;
        LocalDate hariIni = LocalDate.now();
        long hariIniCount = semuaTransaksi.stream()
                .filter(t -> t.masuk_parkir != null && t.masuk_parkir.toLocalDate().equals(hariIni))
                .count();
        long trxMemberCount = semuaTransaksi.stream()
                .filter(t -> t.id_member != null)
                .count();
        long jumlahAdmin = semuaUser.stream()
                .filter(u -> "admin".equalsIgnoreCase(u.otoritas))
                .count();

        // Sidebar badges
        lblBadgeKasir.setText(String.valueOf(totalParkir));
        lblBadgeTransaksi.setText(String.valueOf(totalTrx));
        lblBadgeMember.setText(String.valueOf(semuaMember.size()));
        lblBadgeUser.setText(String.valueOf(semuaUser.size()));

        // Overview KPIs
        lblStatParkir.setText(String.valueOf(totalParkir));
        lblStatParkirSub.setText(totalParkir == 0 ? "Area parkir kosong" : "Menunggu checkout kasir");
        lblStatHariIni.setText(String.valueOf(hariIniCount));
        lblStatHariIniSub.setText("Total seluruhnya: " + totalTrx + " transaksi");
        lblStatMember.setText(String.valueOf(semuaMember.size()));
        lblStatMemberSub.setText("Kendaraan terdaftar aktif");
        lblStatUser.setText(String.valueOf(semuaUser.size()));
        lblStatUserSub.setText(jumlahAdmin + " admin • " + (semuaUser.size() - jumlahAdmin) + " petugas");

        // Overview summary bars
        lblOverviewParkirCount.setText(totalParkir + " aktif");
        lblRingkasanSelesai.setText(totalSelesai + " / " + totalTrx);
        pbRingkasanSelesai.setProgress(totalTrx == 0 ? 0.0 : (double) totalSelesai / totalTrx);

        lblRingkasanMember.setText(trxMemberCount + " / " + totalTrx);
        pbRingkasanMember.setProgress(totalTrx == 0 ? 0.0 : (double) trxMemberCount / totalTrx);

        tblOverviewParkir.setItems(FXCollections.observableArrayList(aktif));

        segarkanTabelKasir();
        segarkanTabelTransaksi();
        segarkanTabelMember();
        segarkanTabelUser();
    }

    private List<Transaksi> transaksiMasihParkir() {
        return semuaTransaksi.stream()
                .filter(t -> t.keluar_parkir == null)
                .sorted(Comparator.comparing((Transaksi t) -> t.masuk_parkir).thenComparingInt(t -> t.id))
                .toList();
    }

    // =========================================================================
    // HALAMAN KASIR KELUAR
    // =========================================================================

    private void segarkanTabelKasir() {
        Transaksi sebelumnya = tblKasir.getSelectionModel().getSelectedItem();
        int idSebelumnya = sebelumnya == null ? -1 : sebelumnya.id;

        String kunci = tfKasirCari.getText() == null ? "" : tfKasirCari.getText().trim().toLowerCase();
        List<Transaksi> tersaring = transaksiMasihParkir().stream()
                .filter(t -> kunci.isEmpty()
                        || cocok(t.no_tiket, kunci)
                        || cocok(t.plat_no, kunci)
                        || cocok(t.mobil, kunci))
                .toList();

        tblKasir.setItems(FXCollections.observableArrayList(tersaring));
        lblKasirJumlah.setText(tersaring.size() + " kendaraan");

        if (idSebelumnya >= 0) {
            pilihTransaksiDiKasir(idSebelumnya);
        } else {
            perbaruiPanelDetailKasir(null);
        }
    }

    private void pilihTransaksiDiKasir(int idTransaksi) {
        for (Transaksi t : tblKasir.getItems()) {
            if (t.id == idTransaksi) {
                tblKasir.getSelectionModel().select(t);
                perbaruiPanelDetailKasir(t);
                return;
            }
        }
        tblKasir.getSelectionModel().clearSelection();
        perbaruiPanelDetailKasir(null);
    }

    private void perbaruiPanelDetailKasir(Transaksi t) {
        boolean ada = t != null;
        setTampil(boxKasirEmpty, !ada);
        setTampil(boxKasirDetail, ada);
        if (!ada) {
            return;
        }
        LocalDateTime sekarang = LocalDateTime.now();
        lblKasirPlat.setText(t.plat_no);
        lblKasirTiket.setText(t.no_tiket);
        lblKasirMobil.setText(t.mobil);
        lblKasirMasuk.setText(t.masukTeks());
        lblKasirKeluarNow.setText(sekarang.format(Transaksi.FORMAT_WAKTU));
        lblKasirDurasi.setText(lamaParkir(t.masuk_parkir, sekarang));

        lblKasirMember.getStyleClass().removeAll("pill-member", "pill-guest");
        if (t.id_member != null) {
            Member m = memberById.get(t.id_member);
            lblKasirMember.setText(m != null ? m.nama + " (#" + m.id + ")" : "Member #" + t.id_member);
            lblKasirMember.getStyleClass().add("pill-member");
        } else {
            lblKasirMember.setText("Non-member");
            lblKasirMember.getStyleClass().add("pill-guest");
        }
    }

    @FXML
    private void handleProsesKeluarKasir() {
        Transaksi t = tblKasir.getSelectionModel().getSelectedItem();
        if (t == null) {
            tampilkanPeringatan("Pilih kendaraan yang akan diproses keluar terlebih dahulu.");
            return;
        }
        LocalDateTime keluar = LocalDateTime.now().withNano(0);
        if (keluar.isBefore(t.masuk_parkir)) {
            tampilkanPeringatan("Waktu masuk tiket ini melebihi waktu sekarang. Perbaiki dulu di menu Transaksi.");
            return;
        }
        String pesan = "No Tiket: " + t.no_tiket
                + "\nPlat No: " + t.plat_no
                + "\nKendaraan: " + t.mobil
                + "\nMasuk: " + t.masukTeks()
                + "\nKeluar: " + keluar.format(Transaksi.FORMAT_WAKTU)
                + "\nLama parkir: " + lamaParkir(t.masuk_parkir, keluar)
                + "\n\nProses kendaraan ini keluar sekarang?";

        if (!konfirmasi("Konfirmasi Keluar", pesan)) {
            return;
        }

        btnKasirProses.setDisable(true);
        CompletableFuture.supplyAsync(() -> {
            try {
                return transaksiHandler.keluarkan(t.id, keluar);
            } catch (SQLException ex) {
                throw new RuntimeException(ex);
            }
        }).whenComplete((baris, err) -> Platform.runLater(() -> {
            btnKasirProses.setDisable(false);
            if (err != null) {
                tanganiErrorDb(err);
                return;
            }
            tfKasirCari.setText("");
            tblKasir.getSelectionModel().clearSelection();
            perbaruiPanelDetailKasir(null);
            muatData(false);
            if (baris == 0) {
                tampilkanPeringatan("Tiket ini sudah diproses keluar atau sudah dihapus.");
            } else {
                tampilkanInfo("Checkout Berhasil", "Kendaraan " + t.plat_no + " berhasil diproses keluar.");
            }
        }));
    }

    // =========================================================================
    // HALAMAN TRANSAKSI (CRUD)
    // =========================================================================

    private void segarkanTabelTransaksi() {
        String kunci = tfTrxCari.getText() == null ? "" : tfTrxCari.getText().trim().toLowerCase();
        String filter = cbTrxFilterStatus.getValue();

        List<Transaksi> tersaring = semuaTransaksi.stream()
                .filter(t -> {
                    if ("Masih Parkir".equals(filter) && t.keluar_parkir != null) {
                        return false;
                    }
                    if ("Sudah Keluar".equals(filter) && t.keluar_parkir == null) {
                        return false;
                    }
                    return kunci.isEmpty()
                            || cocok(t.no_tiket, kunci)
                            || cocok(t.plat_no, kunci)
                            || cocok(t.mobil, kunci);
                })
                .toList();

        tblTransaksi.setItems(FXCollections.observableArrayList(tersaring));
    }

    private void perbaruiPilihanMemberCombo() {
        Member pilihanLama = cbTrxMember.getValue();
        Integer idLama = (pilihanLama == null || pilihanLama == BUKAN_MEMBER) ? null : pilihanLama.id;

        sedangMengisiFormTrx = true;
        try {
            var items = FXCollections.<Member>observableArrayList();
            items.add(BUKAN_MEMBER);
            items.addAll(semuaMember);
            cbTrxMember.setItems(items);
            pilihMemberDiCombo(idLama);
        } finally {
            sedangMengisiFormTrx = false;
        }
    }

    private void pilihMemberDiCombo(Integer idMember) {
        cbTrxMember.getSelectionModel().select(0);
        if (idMember == null) {
            return;
        }
        for (int i = 1; i < cbTrxMember.getItems().size(); i++) {
            if (cbTrxMember.getItems().get(i).id == idMember) {
                cbTrxMember.getSelectionModel().select(i);
                return;
            }
        }
    }

    private void isiFormTransaksi(Transaksi t) {
        sedangMengisiFormTrx = true;
        try {
            tfTrxNoTiket.setText(t.no_tiket);
            tfTrxPlat.setText(t.plat_no);
            tfTrxMobil.setText(t.mobil);
            tfTrxMasuk.setText(t.masukTeks());
            tfTrxKeluar.setText(t.keluar_parkir == null ? "" : t.keluarTeks());
            pilihMemberDiCombo(t.id_member);
        } finally {
            sedangMengisiFormTrx = false;
        }
    }

    private void bersihFormTransaksi() {
        sedangMengisiFormTrx = true;
        try {
            LocalDateTime sekarang = LocalDateTime.now();
            tfTrxNoTiket.setText("TKT-" + sekarang.format(FORMAT_TIKET));
            tfTrxPlat.setText("");
            tfTrxMobil.setText("");
            tfTrxMasuk.setText(sekarang.format(Transaksi.FORMAT_WAKTU));
            tfTrxKeluar.setText("");
            pilihMemberDiCombo(null);
        } finally {
            sedangMengisiFormTrx = false;
        }
    }

    private void perbaruiStatusTombolTrx() {
        boolean ada = trxDipilih != null;
        btnTrxSimpan.setDisable(ada);
        btnTrxUbah.setDisable(!ada);
        btnTrxHapus.setDisable(!ada);
        lblTrxFormMode.setText(ada ? "Edit #" + trxDipilih.id : "Baru");
    }

    private Transaksi bacaFormTransaksi() {
        String noTiket = wajib("No Tiket", tfTrxNoTiket);
        String plat = wajib("Plat Nomor", tfTrxPlat).toUpperCase();
        String mobil = wajib("Tipe Mobil", tfTrxMobil);
        LocalDateTime masuk = bacaWaktu("Waktu masuk", wajib("Waktu masuk", tfTrxMasuk));
        String teksKeluar = tfTrxKeluar.getText().trim();
        LocalDateTime keluar = teksKeluar.isEmpty() ? null : bacaWaktu("Waktu keluar", teksKeluar);
        if (keluar != null && keluar.isBefore(masuk)) {
            throw new IllegalArgumentException("Waktu keluar tidak boleh sebelum waktu masuk.");
        }
        Member m = cbTrxMember.getValue();
        Integer idMember = (m == null || m == BUKAN_MEMBER) ? null : m.id;
        return new Transaksi(noTiket, plat, mobil, masuk, keluar, idMember);
    }

    @FXML
    private void handleGenerateTiket() {
        tfTrxNoTiket.setText("TKT-" + LocalDateTime.now().format(FORMAT_TIKET));
    }

    @FXML
    private void handleTrxMasukSekarang() {
        tfTrxMasuk.setText(LocalDateTime.now().format(Transaksi.FORMAT_WAKTU));
    }

    @FXML
    private void handleTrxKeluarSekarang() {
        tfTrxKeluar.setText(LocalDateTime.now().format(Transaksi.FORMAT_WAKTU));
    }

    @FXML
    private void handleTrxKeluarKosong() {
        tfTrxKeluar.setText("");
    }

    @FXML
    private void handleSimpanTrx() {
        try {
            Transaksi baru = bacaFormTransaksi();
            jalankanAksiDb("Transaksi", "disimpan", () -> transaksiHandler.tambah(baru), this::handleResetTrx);
        } catch (IllegalArgumentException ex) {
            tampilkanPeringatan(ex.getMessage());
        }
    }

    @FXML
    private void handleUbahTrx() {
        if (trxDipilih == null) {
            return;
        }
        try {
            Transaksi baru = bacaFormTransaksi();
            baru.id = trxDipilih.id;
            jalankanAksiDb("Transaksi", "diubah", () -> transaksiHandler.ubah(baru), this::handleResetTrx);
        } catch (IllegalArgumentException ex) {
            tampilkanPeringatan(ex.getMessage());
        }
    }

    @FXML
    private void handleHapusTrx() {
        if (trxDipilih == null) {
            return;
        }
        if (konfirmasi("Konfirmasi Hapus", "Hapus transaksi tiket " + trxDipilih.no_tiket + " (" + trxDipilih.plat_no + ")?")) {
            int id = trxDipilih.id;
            jalankanAksiDb("Transaksi", "dihapus", () -> transaksiHandler.hapus(id), this::handleResetTrx);
        }
    }

    @FXML
    private void handleResetTrx() {
        tblTransaksi.getSelectionModel().clearSelection();
        trxDipilih = null;
        bersihFormTransaksi();
        perbaruiStatusTombolTrx();
    }

    // =========================================================================
    // HALAMAN MEMBER (CRUD)
    // =========================================================================

    private void segarkanTabelMember() {
        String kunci = tfMemberCari.getText() == null ? "" : tfMemberCari.getText().trim().toLowerCase();
        List<Member> tersaring = semuaMember.stream()
                .filter(m -> kunci.isEmpty()
                        || cocok(m.nama, kunci)
                        || cocok(m.email, kunci)
                        || cocok(m.mobil, kunci)
                        || cocok(m.plat_no, kunci))
                .toList();

        tblMember.setItems(FXCollections.observableArrayList(tersaring));
        lblMemberCount.setText(tersaring.size() + " member");
    }

    private void isiFormMember(Member m) {
        tfMemberNama.setText(m.nama == null ? "" : m.nama);
        tfMemberEmail.setText(m.email == null ? "" : m.email);
        tfMemberMobil.setText(m.mobil == null ? "" : m.mobil);
        tfMemberPlat.setText(m.plat_no == null ? "" : m.plat_no);
    }

    private void bersihFormMember() {
        tfMemberNama.setText("");
        tfMemberEmail.setText("");
        tfMemberMobil.setText("");
        tfMemberPlat.setText("");
    }

    private void perbaruiStatusTombolMember() {
        boolean ada = memberDipilih != null;
        btnMemberSimpan.setDisable(ada);
        btnMemberUbah.setDisable(!ada);
        btnMemberHapus.setDisable(!ada);
        lblMemberFormMode.setText(ada ? "Edit #" + memberDipilih.id : "Baru");
    }

    private Member bacaFormMember() {
        String nama = wajib("Nama", tfMemberNama);
        String email = tfMemberEmail.getText().trim();
        if (!email.isEmpty()) {
            cekEmail(email);
        }
        String mobil = wajib("Tipe Mobil", tfMemberMobil);
        String plat = wajib("Plat Nomor", tfMemberPlat).toUpperCase();
        return new Member(nama, email, mobil, plat);
    }

    @FXML
    private void handleSimpanMember() {
        try {
            Member baru = bacaFormMember();
            jalankanAksiDb("Member", "disimpan", () -> memberHandler.tambah(baru), this::handleResetMember);
        } catch (IllegalArgumentException ex) {
            tampilkanPeringatan(ex.getMessage());
        }
    }

    @FXML
    private void handleUbahMember() {
        if (memberDipilih == null) {
            return;
        }
        try {
            Member baru = bacaFormMember();
            baru.id = memberDipilih.id;
            jalankanAksiDb("Member", "diubah", () -> memberHandler.ubah(baru), this::handleResetMember);
        } catch (IllegalArgumentException ex) {
            tampilkanPeringatan(ex.getMessage());
        }
    }

    @FXML
    private void handleHapusMember() {
        if (memberDipilih == null) {
            return;
        }
        if (konfirmasi("Konfirmasi Hapus", "Hapus data member " + memberDipilih.nama + " (" + memberDipilih.plat_no + ")?")) {
            int id = memberDipilih.id;
            jalankanAksiDb("Member", "dihapus", () -> memberHandler.hapus(id), this::handleResetMember);
        }
    }

    @FXML
    private void handleResetMember() {
        tblMember.getSelectionModel().clearSelection();
        memberDipilih = null;
        bersihFormMember();
        perbaruiStatusTombolMember();
    }

    // =========================================================================
    // HALAMAN USER (CRUD)
    // =========================================================================

    private void segarkanTabelUser() {
        String kunci = tfUserCari.getText() == null ? "" : tfUserCari.getText().trim().toLowerCase();
        String filter = cbUserFilterOtoritas.getValue();

        List<User> tersaring = semuaUser.stream()
                .filter(u -> {
                    if (filter != null && !"Semua".equals(filter) && !filter.equalsIgnoreCase(u.otoritas)) {
                        return false;
                    }
                    return kunci.isEmpty()
                            || cocok(u.nama, kunci)
                            || cocok(u.email, kunci)
                            || cocok(u.otoritas, kunci)
                            || cocok(u.no_hp, kunci);
                })
                .toList();

        tblUser.setItems(FXCollections.observableArrayList(tersaring));
    }

    private void isiFormUser(User u) {
        tfUserNama.setText(u.nama == null ? "" : u.nama);
        tfUserEmail.setText(u.email == null ? "" : u.email);
        cbUserOtoritas.setValue(u.otoritas == null ? "admin" : u.otoritas);
        tfUserNoHp.setText(u.no_hp == null ? "" : u.no_hp);
    }

    private void bersihFormUser() {
        tfUserNama.setText("");
        tfUserEmail.setText("");
        cbUserOtoritas.getSelectionModel().selectFirst();
        tfUserNoHp.setText("");
    }

    private void perbaruiStatusTombolUser() {
        boolean ada = userDipilih != null;
        btnUserSimpan.setDisable(ada);
        btnUserUbah.setDisable(!ada);
        btnUserHapus.setDisable(!ada);
        lblUserFormMode.setText(ada ? "Edit #" + userDipilih.id : "Baru");
    }

    private User bacaFormUser() {
        String nama = wajib("Nama", tfUserNama);
        String email = wajib("Email", tfUserEmail);
        cekEmail(email);
        String otoritas = cbUserOtoritas.getValue();
        if (otoritas == null || otoritas.isBlank()) {
            otoritas = "petugas";
        }
        String noHp = tfUserNoHp.getText().trim();
        if (!noHp.isEmpty() && !noHp.matches("\\d{10,13}")) {
            throw new IllegalArgumentException("No. Telp harus berupa 10 sampai 13 digit angka.");
        }
        return new User(nama, email, otoritas, noHp);
    }

    @FXML
    private void handleSimpanUser() {
        try {
            User baru = bacaFormUser();
            jalankanAksiDb("User", "disimpan", () -> userHandler.tambah(baru), this::handleResetUser);
        } catch (IllegalArgumentException ex) {
            tampilkanPeringatan(ex.getMessage());
        }
    }

    @FXML
    private void handleUbahUser() {
        if (userDipilih == null) {
            return;
        }
        try {
            User baru = bacaFormUser();
            baru.id = userDipilih.id;
            jalankanAksiDb("User", "diubah", () -> userHandler.ubah(baru), this::handleResetUser);
        } catch (IllegalArgumentException ex) {
            tampilkanPeringatan(ex.getMessage());
        }
    }

    @FXML
    private void handleHapusUser() {
        if (userDipilih == null) {
            return;
        }
        if (konfirmasi("Konfirmasi Hapus", "Hapus data user " + userDipilih.nama + " (" + userDipilih.email + ")?")) {
            int id = userDipilih.id;
            jalankanAksiDb("User", "dihapus", () -> userHandler.hapus(id), this::handleResetUser);
        }
    }

    @FXML
    private void handleResetUser() {
        tblUser.getSelectionModel().clearSelection();
        userDipilih = null;
        bersihFormUser();
        perbaruiStatusTombolUser();
    }

    // =========================================================================
    // PELUNCUR FORM SWING (OPSIONAL / PRAKTIKUM)
    // =========================================================================

    @FXML
    private void handleBukaFormUser() {
        handlerSwing.bukaAtauFokus("P11FormUser", "Form User",
                () -> new FormUser(() -> muatData(false)));
    }

    @FXML
    private void handleBukaFormMember() {
        handlerSwing.bukaAtauFokus("P11FormMember", "Form Member",
                () -> new FormMember(() -> muatData(false)));
    }

    @FXML
    private void handleBukaFormTrx() {
        handlerSwing.bukaAtauFokus("P11FormTransaksi", "Form Transaksi",
                () -> new FormTransaksi(() -> muatData(false)));
    }

    @FXML
    private void handleBukaFormKasir() {
        handlerSwing.bukaAtauFokus("P11FormKasir", "Form Kasir",
                () -> new FormKasir(() -> muatData(false)));
    }

    @FXML
    private void handleTutupSemuaSwing() {
        handlerSwing.tutupSemuaSwing();
    }

    private void onStatusSwing(String pesan, int jumlahAktif) {
        Platform.runLater(() -> {
            lblStatusMessage.setText(pesan);
            lblJumlahAktif.setText(jumlahAktif + " jendela Swing aktif");
            lblBadgeSwing.setText(String.valueOf(jumlahAktif));
        });
    }

    // =========================================================================
    // UTILITAS DB, VALIDASI, & KOMPONEN TABEL
    // =========================================================================

    private void jalankanAksiDb(String namaData, String hasilAksi, AksiDb aksi, Runnable setelahSukses) {
        CompletableFuture.supplyAsync(() -> {
            try {
                return aksi.jalankan();
            } catch (SQLException ex) {
                throw new RuntimeException(ex);
            }
        }).whenComplete((n, err) -> Platform.runLater(() -> {
            if (err != null) {
                tanganiErrorDb(err);
                return;
            }
            setelahSukses.run();
            muatData(false);
            if (n == 0) {
                tampilkanPeringatan("Data tidak ditemukan, mungkin sudah dihapus.");
            } else {
                lblStatusMessage.setText("✅ Data " + namaData + " berhasil " + hasilAksi + ".");
            }
        }));
    }

    private void tanganiErrorDb(Throwable err) {
        Throwable cause = err;
        while (cause.getCause() != null && !(cause instanceof SQLException)) {
            cause = cause.getCause();
        }
        if (cause instanceof SQLIntegrityConstraintViolationException) {
            tampilkanPeringatan("Data bentrok: email, plat nomor, atau no tiket sudah dipakai.");
        } else {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Kesalahan Database");
            alert.setHeaderText(null);
            alert.setContentText("Gagal mengakses database: " + cause.getMessage());
            alert.showAndWait();
        }
    }

    private static void kunciLebarKolomId(TableView<?> tabel) {
        TableColumn<?, ?> kolomId = tabel.getColumns().get(0);
        kolomId.setMinWidth(56);
        kolomId.setMaxWidth(56);
    }

    private static <T, V> TableColumn<T, V> kolom(String judul, Function<T, V> nilai) {
        TableColumn<T, V> kolom = new TableColumn<>(judul);
        kolom.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(nilai.apply(c.getValue())));
        return kolom;
    }

    private TableColumn<Transaksi, Transaksi> kolomMemberBadge() {
        TableColumn<Transaksi, Transaksi> col = new TableColumn<>("Member");
        col.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        col.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Transaksi item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label pill = new Label();
                if (item.id_member != null) {
                    Member m = memberById.get(item.id_member);
                    pill.setText(m != null ? m.nama : "Member #" + item.id_member);
                    pill.getStyleClass().add("pill-member");
                } else {
                    pill.setText("Non-member");
                    pill.getStyleClass().add("pill-guest");
                }
                setText(null);
                setGraphic(pill);
            }
        });
        return col;
    }

    private TableColumn<Transaksi, Transaksi> kolomKeluarBadge() {
        TableColumn<Transaksi, Transaksi> col = new TableColumn<>("Keluar / Status");
        col.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        col.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Transaksi item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                if (item.keluar_parkir == null) {
                    Label pill = new Label("Masih parkir");
                    pill.getStyleClass().add("pill-parked");
                    setText(null);
                    setGraphic(pill);
                } else {
                    setGraphic(null);
                    setText(item.keluarTeks());
                }
            }
        });
        return col;
    }

    private TableColumn<User, String> kolomOtoritasBadge() {
        TableColumn<User, String> col = new TableColumn<>("Otoritas");
        col.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().otoritas));
        col.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(String otoritas, boolean empty) {
                super.updateItem(otoritas, empty);
                if (empty || otoritas == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label pill = new Label(otoritas);
                pill.getStyleClass().add("admin".equalsIgnoreCase(otoritas) ? "pill-admin" : "pill-petugas");
                setText(null);
                setGraphic(pill);
            }
        });
        return col;
    }

    private static String lamaParkir(LocalDateTime masuk, LocalDateTime sampai) {
        if (masuk == null || sampai == null) {
            return "-";
        }
        long menit = Math.max(0, java.time.Duration.between(masuk, sampai).toMinutes());
        return (menit / 60) + " jam " + (menit % 60) + " menit";
    }

    private static boolean cocok(String teks, String kunci) {
        return teks != null && teks.toLowerCase().contains(kunci);
    }

    private static String wajib(String label, TextField isian) {
        String nilai = isian.getText().trim();
        if (nilai.isEmpty()) {
            throw new IllegalArgumentException(label + " wajib diisi.");
        }
        return nilai;
    }

    private static void cekEmail(String email) {
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Format email tidak valid.");
        }
    }

    private static LocalDateTime bacaWaktu(String label, String teks) {
        try {
            return LocalDateTime.parse(teks, Transaksi.FORMAT_WAKTU);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(label + " harus berformat yyyy-MM-dd HH:mm.");
        }
    }

    private void tampilkanPeringatan(String pesan) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Validasi");
        alert.setHeaderText(null);
        alert.setContentText(pesan);
        alert.showAndWait();
    }

    private void tampilkanInfo(String judul, String pesan) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(judul);
        alert.setHeaderText(null);
        alert.setContentText(pesan);
        alert.showAndWait();
    }

    private boolean konfirmasi(String judul, String pesan) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(judul);
        alert.setHeaderText(null);
        alert.setContentText(pesan);
        Optional<ButtonType> hasil = alert.showAndWait();
        return hasil.isPresent() && hasil.get() == ButtonType.OK;
    }
}
