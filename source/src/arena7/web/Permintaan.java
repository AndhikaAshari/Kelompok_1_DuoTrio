package arena7.web;

import com.sun.net.httpserver.HttpExchange;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Pembungkus permintaan HTTP: metode, jalur, parameter query, isian formulir, dan cookie. */
public final class Permintaan {

    /** Batas isi permintaan (byte). Formulir situs ini jauh lebih kecil dari ini. */
    public static final int BATAS_BODY = 8 * 1024;

    private final String metode;
    private final String jalur;
    private final Map<String, String> query;
    private final Map<String, String> form;
    private final Map<String, String> cookie;

    public Permintaan(HttpExchange ex) throws IOException, PermintaanDitolakException {
        this.metode = ex.getRequestMethod();
        this.jalur = ex.getRequestURI().getRawPath();
        this.query = uraikan(ex.getRequestURI().getRawQuery());
        this.form = "POST".equals(metode) ? uraikan(bacaIsi(ex.getRequestBody())) : new HashMap<String, String>();
        this.cookie = uraikanCookie(ex.getRequestHeaders().getFirst("Cookie"));
    }

    private static String bacaIsi(InputStream in) throws IOException, PermintaanDitolakException {
        ByteArrayOutputStream hasil = new ByteArrayOutputStream();
        byte[] buf = new byte[1024];
        int n;
        while ((n = in.read(buf)) != -1) {
            hasil.write(buf, 0, n);
            if (hasil.size() > BATAS_BODY) {
                throw new PermintaanDitolakException(413, "Data yang dikirim terlalu besar.");
            }
        }
        return new String(hasil.toByteArray(), StandardCharsets.UTF_8);
    }

    /**
     * Menguraikan "a=1&b=dua+kata" menjadi peta. Karakter %XX dan + didekode (UTF-8).
     * Bila satu nama muncul berkali-kali, yang pertama dipakai.
     */
    public static Map<String, String> uraikan(String teks) throws PermintaanDitolakException {
        Map<String, String> hasil = new LinkedHashMap<>();
        if (teks == null || teks.isEmpty()) {
            return hasil;
        }
        for (String pasang : teks.split("&")) {
            if (pasang.isEmpty()) {
                continue;
            }
            int sama = pasang.indexOf('=');
            String nama = sama < 0 ? pasang : pasang.substring(0, sama);
            String nilai = sama < 0 ? "" : pasang.substring(sama + 1);
            try {
                String n = URLDecoder.decode(nama, StandardCharsets.UTF_8.name());
                if (!hasil.containsKey(n)) {
                    hasil.put(n, URLDecoder.decode(nilai, StandardCharsets.UTF_8.name()));
                }
            } catch (IllegalArgumentException | UnsupportedEncodingException e) {
                throw new PermintaanDitolakException(400, "Permintaan tidak dapat dibaca.");
            }
        }
        return hasil;
    }

    private static Map<String, String> uraikanCookie(String header) {
        Map<String, String> hasil = new HashMap<>();
        if (header == null) {
            return hasil;
        }
        for (String bagian : header.split(";")) {
            int sama = bagian.indexOf('=');
            if (sama > 0) {
                hasil.putIfAbsent(bagian.substring(0, sama).trim(), bagian.substring(sama + 1).trim());
            }
        }
        return hasil;
    }

    public String getMetode() { return metode; }
    public String getJalur() { return jalur; }
    public String query(String nama) { return query.getOrDefault(nama, ""); }
    public String form(String nama) { return form.getOrDefault(nama, ""); }
    /** Isian formulir bila ada, selain itu parameter query. */
    public String param(String nama) { return form.containsKey(nama) ? form.get(nama) : query(nama); }
    public String cookie(String nama) { return cookie.getOrDefault(nama, ""); }
}
