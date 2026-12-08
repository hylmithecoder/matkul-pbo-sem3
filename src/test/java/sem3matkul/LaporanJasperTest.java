package sem3matkul;

import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperPrint;
import sem3matkul.core.LaporanJasper;
import sem3matkul.pertemuan10.koneksi.KoneksiDB;
import sem3matkul.simpleparking.koneksi.KoneksiParkir;

import java.io.File;
import java.sql.Connection;

/** Mengisi keempat template laporan dari database lokal dan mengekspornya ke build/laporan/*.pdf. */
public class LaporanJasperTest {
    public static void main(String[] args) throws Exception {
        File folder = new File("build/laporan");
        folder.mkdirs();
        try (Connection conn = KoneksiDB.getKoneksi()) {
            for (String template : new String[]{"perpustakaan", "buku", "peminjaman"}) {
                ekspor(template, conn, folder);
            }
        }
        try (Connection conn = KoneksiParkir.DB.getKoneksi()) {
            ekspor("parkir", conn, folder);
        }
        System.out.println("LAPORAN JASPER VERIFICATION PASSED");
    }

    private static void ekspor(String template, Connection conn, File folder) throws Exception {
        JasperPrint laporan = LaporanJasper.isi(template, conn);
        if (laporan.getPages().isEmpty()) {
            throw new AssertionError("Laporan kosong: " + template);
        }
        File pdf = new File(folder, template + ".pdf");
        JasperExportManager.exportReportToPdfFile(laporan, pdf.getPath());
        System.out.println("OK: " + pdf + " (" + laporan.getPages().size() + " halaman)");
    }
}
