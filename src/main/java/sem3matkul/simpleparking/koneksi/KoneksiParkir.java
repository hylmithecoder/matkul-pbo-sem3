package sem3matkul.simpleparking.koneksi;

import sem3matkul.core.KoneksiDB;

/** Koneksi modul SimpleParking; nama database cukup diatur di sini. */
public final class KoneksiParkir {

    public static final KoneksiDB DB = new KoneksiDB("db_system_parking");

    private KoneksiParkir() {
    }
}
