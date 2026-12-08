package sem3matkul.core;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import net.sf.jasperreports.view.JasperViewer;

import javax.swing.JFrame;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mengisi template Jaspersoft Studio (.jrxml) di {@code resources/sem3matkul/laporan}
 * dengan data dari koneksi JDBC, lalu menampilkannya di jendela JasperViewer.
 * Template disimpan sama persis dengan yang ada di Jaspersoft Studio.
 */
public final class LaporanJasper {

    private static final String FOLDER = "sem3matkul/laporan";

    /** Data adapter (.jrdax) hanya untuk Preview di Studio; aplikasi memakai koneksinya sendiri. */
    private static final String PROPERTI_DATA_ADAPTER = "net.sf.jasperreports.data.adapter";

    /** Template menulis "logo_polmed.png" tanpa folder, jadi berkasnya dicari di sebelah template seperti di Studio. */
    private static final ClassLoader LOADER_FOLDER = new ClassLoader(LaporanJasper.class.getClassLoader()) {
        @Override
        public URL getResource(String nama) {
            URL url = super.getResource(FOLDER + "/" + nama);
            return url != null ? url : super.getResource(nama);
        }
    };

    private static final Map<String, JasperReport> CACHE = new ConcurrentHashMap<>();

    private LaporanJasper() {
    }

    /**
     * Menjalankan query di dalam template dan menghasilkan laporan siap tampil.
     * Panggil di luar UI thread karena proses compile dan query bisa memakan waktu.
     *
     * @param template nama berkas tanpa ekstensi, misalnya {@code "parkir"}
     */
    public static JasperPrint isi(String template, Connection conn) throws JRException {
        JasperReport laporan = CACHE.get(template);
        if (laporan == null) {
            laporan = compile(template);
            CACHE.put(template, laporan);
        }
        Map<String, Object> parameter = new HashMap<>();
        parameter.put(JRParameter.REPORT_CLASS_LOADER, LOADER_FOLDER);
        return JasperFillManager.fillReport(laporan, parameter, conn);
    }

    /** Jendela pratinjau dengan tombol cetak dan simpan (PDF, DOCX, XLSX, dll). Panggil di EDT. */
    public static JFrame buatViewer(JasperPrint laporan, String judul) {
        JasperViewer viewer = new JasperViewer(laporan, false); // false: jangan matikan aplikasi saat ditutup
        viewer.setTitle(judul);
        viewer.setLocationRelativeTo(null);
        return viewer;
    }

    private static JasperReport compile(String template) throws JRException {
        String lokasi = "/" + FOLDER + "/" + template + ".jrxml";
        try (InputStream in = LaporanJasper.class.getResourceAsStream(lokasi)) {
            if (in == null) {
                throw new JRException("Template laporan tidak ditemukan: " + lokasi);
            }
            JasperDesign desain = JRXmlLoader.load(in);
            desain.removeProperty(PROPERTI_DATA_ADAPTER);
            return JasperCompileManager.compileReport(desain);
        } catch (IOException e) {
            throw new JRException("Gagal membaca template laporan: " + lokasi, e);
        }
    }
}
