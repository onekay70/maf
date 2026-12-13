package com.samara.myapp.penjana;

import com.samara.myapp.domain.Modul;
import com.samara.myapp.repo.ModulRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Penjana CRUD: daripada struktur jadual, jana Entity, Repository, Service, Form, Controller (+ API),
 * templat Thymeleaf dan migrasi Flyway (+ menu). Templat kod dalam classpath:penjana/*.tpl boleh disunting.
 */
@Service
public class PenjanaService {

    public record GenFail(String path, String content) {}

    private record Kol(String nama, String camel, String pascal, String label, String jenis, String jt,
                       boolean wajib, boolean unik, boolean papar, boolean cari,
                       int panjang, int presisi, int skala) {
        String pref() { return "BOOLEAN".equals(jenis) ? "is" : "get"; }
        String sql() {
            String t = switch (jenis) {
                case "STRING" -> "VARCHAR(" + panjang + ")";
                case "TEXT" -> "TEXT";
                case "INTEGER" -> "INTEGER";
                case "LONG" -> "BIGINT";
                case "DECIMAL" -> "NUMERIC(" + presisi + "," + skala + ")";
                case "BOOLEAN" -> "BOOLEAN";
                case "DATE" -> "DATE";
                default -> "TIMESTAMP";
            };
            if ("BOOLEAN".equals(jenis)) return t + " NOT NULL DEFAULT FALSE";
            return t + (wajib ? " NOT NULL" : "") + (unik ? " UNIQUE" : "");
        }
    }

    public static final Map<String, String> JENIS = new LinkedHashMap<>();
    static {
        JENIS.put("STRING", "Teks pendek (VARCHAR)");
        JENIS.put("TEXT", "Teks panjang (TEXT)");
        JENIS.put("INTEGER", "Nombor bulat (INTEGER)");
        JENIS.put("LONG", "Nombor bulat besar (BIGINT)");
        JENIS.put("DECIMAL", "Perpuluhan (NUMERIC)");
        JENIS.put("BOOLEAN", "Ya/Tidak (BOOLEAN)");
        JENIS.put("DATE", "Tarikh (DATE)");
        JENIS.put("DATETIME", "Tarikh dan masa (TIMESTAMP)");
    }

    private static final Pattern RE_ENTITI = Pattern.compile("^[A-Z][A-Za-z0-9]{1,39}$");
    private static final Pattern RE_SNAKE = Pattern.compile("^[a-z][a-z0-9_]{0,50}$");
    private static final Pattern RE_KOD = Pattern.compile("^[A-Z][A-Z0-9_]{1,49}$");
    private static final Pattern RE_LABEL = Pattern.compile("^[\\p{L}0-9 ()/.,-]{1,60}$");
    private static final Pattern RE_IKON = Pattern.compile("^[a-z0-9 -]{1,50}$");
    private static final Pattern RE_FAIL_V = Pattern.compile("^V(\\d+)__.*\\.sql$");

    private static final Set<String> JAVA_KEYWORDS = Set.of("abstract", "assert", "boolean", "break", "byte", "case",
            "catch", "char", "class", "const", "continue", "default", "do", "double", "else", "enum", "extends", "final",
            "finally", "float", "for", "goto", "if", "implements", "import", "instanceof", "int", "interface", "long",
            "native", "new", "package", "private", "protected", "public", "return", "short", "static", "strictfp",
            "super", "switch", "synchronized", "this", "throw", "throws", "transient", "try", "void", "volatile",
            "while", "true", "false", "null", "var", "record", "yield");
    private static final Set<String> SQL_RESERVED = Set.of("user", "order", "group", "table", "select", "from", "where",
            "index", "check", "column", "default", "primary", "references", "constraint", "limit", "offset", "grant",
            "desc", "asc", "end", "case", "when", "then", "else", "all", "and", "or", "not", "null", "true", "false",
            "in", "is", "like", "union", "join", "on", "as", "by", "having", "create", "drop", "alter", "analyse",
            "analyze", "both", "cast", "current_date", "current_time", "current_timestamp", "current_user", "distinct",
            "do", "except", "fetch", "for", "foreign", "initially", "intersect", "into", "leading", "localtime",
            "localtimestamp", "only", "placing", "returning", "session_user", "some", "symmetric", "trailing",
            "unique", "using", "variadic", "window", "with");
    private static final Set<String> LAJUR_TERHAD = Set.of("id", "id_daftar", "tarikh_daftar", "id_kemaskini", "tarikh_kemaskini");
    private static final List<String> LAJUR_AUDIT_WAJIB = List.of("id_daftar", "tarikh_daftar", "id_kemaskini", "tarikh_kemaskini");
    private static final Set<String> CAMEL_TERHAD = Set.of("id", "audit", "auditSnapshot", "idDaftar", "tarikhDaftar",
            "idKemaskini", "tarikhKemaskini");
    private static final Set<String> SLUG_TERHAD = Set.of("pengguna", "peranan", "peranan-pengguna", "modul",
            "capaian-modul", "kod", "jejak-audit", "log-emel", "katalog", "post", "sokongan", "komunikasi",
            "api-docs", "penjana", "templat", "hantar", "dashboard");

    @PersistenceContext
    private EntityManager em;

    private final JdbcTemplate jdbc;
    private final ModulRepository modulRepo;

    @Value("${app.generator.enabled:false}") private boolean aktif;
    @Value("${app.generator.project-dir:}") private String projectDir;

    public PenjanaService(JdbcTemplate jdbc, ModulRepository modulRepo) {
        this.jdbc = jdbc;
        this.modulRepo = modulRepo;
    }

    // ================================================================= konfigurasi
    public boolean tulisAktif() { return aktif && projekSah() != null; }
    public boolean tulisDimatikan() { return !aktif; }
    public String projectDir() { return projectDir == null ? "" : projectDir; }

    private Path projekSah() {
        if (projectDir == null || projectDir.isBlank()) return null;
        Path p = Path.of(projectDir).toAbsolutePath().normalize();
        return Files.isRegularFile(p.resolve("pom.xml")) && Files.isDirectory(p.resolve("src/main/java")) ? p : null;
    }

    public List<Modul> indukBoleh() {
        return modulRepo.findAll().stream().filter(m -> m.getUrl() == null)
                .sorted(Comparator.comparing(Modul::getKeterangan)).toList();
    }

    // ================================================================= pengesahan
    public List<String> sahkan(GenForm f) {
        List<String> r = new ArrayList<>();
        String e = nz(f.getEntiti());
        if (!RE_ENTITI.matcher(e).matches()) {
            r.add("Nama entiti mesti PascalCase (cth. Produk, KategoriProduk), 2-40 aksara, huruf dan nombor sahaja.");
        } else {
            if (JAVA_KEYWORDS.contains(e.toLowerCase())) r.add("Nama entiti ialah kata kunci Java.");
            if (entitiWujud(e)) r.add("Entiti '" + e + "' sudah wujud dalam projek.");
            String slug = kebab(e);
            if (SLUG_TERHAD.contains(slug)) r.add("URL /admin/" + slug + " dikhaskan untuk modul sedia ada. Pilih nama lain.");
            Path p = projekSah();
            if (p != null && Files.exists(p.resolve("src/main/java/com/samara/myapp/modul/" + pakej(e)))) {
                r.add("Folder modul/" + pakej(e) + " sudah wujud dalam projek.");
            }
        }
        if (!RE_LABEL.matcher(nz(f.getLabel())).matches()) {
            r.add("Label wajib (1-60 aksara; huruf, nombor, ruang dan ( ) / . , - sahaja).");
        }
        String jadual = nz(f.getJadual());
        Map<String, String> jenisDb = Map.of();
        if (!RE_SNAKE.matcher(jadual).matches()) {
            r.add("Nama jadual mesti huruf kecil/nombor/_ (cth. produk_kategori).");
        } else {
            if (SQL_RESERVED.contains(jadual)) r.add("Nama jadual '" + jadual + "' ialah kata terpelihara SQL.");
            if (f.isJadualSedia()) {
                // Baca semula jadual sebenar: pastikan setiap lajur borang wujud dan jenisnya sepadan,
                // supaya entiti yang dijana lulus ddl-auto=validate.
                JadualInfo info = importJadual(jadual);
                r.addAll(info.ralat());
                jenisDb = info.lajur().stream()
                        .collect(java.util.stream.Collectors.toMap(LajurForm::getNama, LajurForm::getJenis));
            } else if (jadualWujud(jadual)) {
                r.add("Jadual '" + jadual + "' sudah wujud dalam pangkalan data. Tandakan 'Jadual sudah wujud' jika anda mahu guna jadual itu.");
            }
        }
        if (f.isMenu()) {
            if (!RE_KOD.matcher(nz(f.getKodModul())).matches()) {
                r.add("Kod modul mesti HURUF BESAR/nombor/_ (cth. PRODUK).");
            } else if (modulRepo.findByKod(f.getKodModul()).isPresent()) {
                r.add("Kod modul '" + f.getKodModul() + "' sudah wujud.");
            }
            if (!RE_IKON.matcher(nz(f.getIkon())).matches()) r.add("Ikon tidak sah (cth. bi bi-box).");
            if (!nz(f.getIndukKod()).isEmpty() && modulRepo.findByKod(f.getIndukKod()).isEmpty()) {
                r.add("Modul induk '" + f.getIndukKod() + "' tidak dijumpai.");
            }
            if (f.getSusunan() == null || f.getSusunan() < 0 || f.getSusunan() > 999) r.add("Susunan menu 0-999.");
        }
        if (f.getVersi() != null && f.getVersi() < 1) r.add("Nombor migrasi mesti 1 atau lebih.");

        List<LajurForm> ls = f.getLajur() == null ? List.of() : f.getLajur();
        if (ls.isEmpty()) r.add("Tambah sekurang-kurangnya satu lajur.");
        if (ls.size() > 40) r.add("Maksimum 40 lajur.");
        Set<String> nama = new HashSet<>(), camel = new HashSet<>();
        int no = 0;
        for (LajurForm c : ls) {
            no++;
            if (parseKol(c, r, no) == null) continue;
            if (!nama.add(c.getNama().trim())) r.add("Lajur #" + no + ": nama '" + c.getNama().trim() + "' berulang.");
            if (!camel.add(camel(c.getNama().trim()))) r.add("Lajur #" + no + ": nama Java berulang.");
        }
        semakRujukan(ls, r);
        if (f.isJadualSedia() && !jenisDb.isEmpty()) {
            for (LajurForm c : ls) {
                String lajurNama = nz(c.getNama());
                if (lajurNama.isEmpty()) continue;
                String db = jenisDb.get(lajurNama);
                if (db == null) {
                    r.add("Lajur '" + lajurNama + "' tiada dalam jadual '" + jadual + "'.");
                } else if (!db.equals(nz(c.getJenis()))) {
                    r.add("Lajur '" + lajurNama + "': jenis borang " + nz(c.getJenis())
                            + " tidak sepadan dengan jenis DB " + db + ".");
                }
            }
        }
        return r;
    }

    /** Kunci asing mesti BIGINT dan merujuk jadual/lajur yang wujud (supaya borang boleh isi pilihan). */
    private void semakRujukan(List<LajurForm> ls, List<String> r) {
        for (LajurForm c : ls) {
            String rj = nz(c.getRujukanJadual());
            if (rj.isEmpty()) continue;
            String pre = "Lajur '" + nz(c.getNama()) + "': ";
            String rl = nz(c.getRujukanLajur()).isEmpty() ? "id" : nz(c.getRujukanLajur());
            if (!RE_SNAKE.matcher(rj).matches()) { r.add(pre + "nama jadual rujukan tidak sah."); continue; }
            if (!RE_SNAKE.matcher(rl).matches()) { r.add(pre + "nama lajur rujukan tidak sah."); continue; }
            if (!"LONG".equals(nz(c.getJenis()))) {
                r.add(pre + "kunci asing mesti jenis LONG (BIGINT) supaya sepadan dengan id jadual rujukan.");
                continue;
            }
            if (!jadualWujud(rj)) { r.add(pre + "jadual rujukan '" + rj + "' tidak dijumpai."); continue; }
            if (!lajurWujud(rj, rl)) r.add(pre + "lajur rujukan '" + rj + "." + rl + "' tidak dijumpai.");
        }
    }

    private boolean lajurWujud(String jadual, String lajur) {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM information_schema.columns "
                + "WHERE table_schema = current_schema() AND table_name = ? AND column_name = ?",
                Integer.class, jadual, lajur);
        return n != null && n > 0;
    }

    private Kol parseKol(LajurForm c, List<String> r, int no) {
        String pre = "Lajur #" + no + ": ";
        String n = nz(c.getNama());
        if (!RE_SNAKE.matcher(n).matches() || n.length() > 41) { if (r != null) r.add(pre + "nama mesti huruf kecil/nombor/_ (maks 41 aksara)."); return null; }
        if (LAJUR_TERHAD.contains(n)) { if (r != null) r.add(pre + "'" + n + "' dijana automatik; buang daripada senarai."); return null; }
        if (SQL_RESERVED.contains(n)) { if (r != null) r.add(pre + "'" + n + "' ialah kata terpelihara SQL."); return null; }
        String camel = camel(n);
        if (JAVA_KEYWORDS.contains(camel) || CAMEL_TERHAD.contains(camel)) { if (r != null) r.add(pre + "nama Java '" + camel + "' tidak dibenarkan."); return null; }
        String label = nz(c.getLabel()).isEmpty() ? tajuk(n) : nz(c.getLabel());
        if (!RE_LABEL.matcher(label).matches()) { if (r != null) r.add(pre + "label tidak sah."); return null; }
        String jenis = nz(c.getJenis());
        if (!JENIS.containsKey(jenis)) { if (r != null) r.add(pre + "jenis tidak sah."); return null; }
        int panjang = 100, presisi = 12, skala = 2;
        String p = nz(c.getPanjang());
        try {
            if ("STRING".equals(jenis) && !p.isEmpty()) {
                panjang = Integer.parseInt(p);
                if (panjang < 1 || panjang > 2000) throw new NumberFormatException();
            } else if ("DECIMAL".equals(jenis) && !p.isEmpty()) {
                String[] a = p.split(",");
                presisi = Integer.parseInt(a[0].trim());
                skala = a.length > 1 ? Integer.parseInt(a[1].trim()) : 0;
                if (presisi < 1 || presisi > 38 || skala < 0 || skala > presisi) throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            if (r != null) r.add(pre + ("STRING".equals(jenis) ? "panjang 1-2000." : "ketepatan format p,s (cth. 12,2)."));
            return null;
        }
        boolean unik = c.isUnik();
        if (unik && ("BOOLEAN".equals(jenis) || "TEXT".equals(jenis))) {
            if (r != null) r.add(pre + "unik tidak sesuai untuk jenis " + jenis + ".");
            return null;
        }
        boolean cari = c.isCari() && ("STRING".equals(jenis) || "TEXT".equals(jenis));
        String jt = switch (jenis) {
            case "STRING", "TEXT" -> "String";
            case "INTEGER" -> "Integer";
            case "LONG" -> "Long";
            case "DECIMAL" -> "BigDecimal";
            case "BOOLEAN" -> "boolean";
            case "DATE" -> "LocalDate";
            default -> "LocalDateTime";
        };
        return new Kol(n, camel, pascal(n), label, jenis, jt, c.isWajib() && !"BOOLEAN".equals(jenis), unik,
                c.isPapar(), cari, panjang, presisi, skala);
    }

    private boolean entitiWujud(String e) {
        return em.getMetamodel().getEntities().stream().anyMatch(x -> x.getName().equalsIgnoreCase(e));
    }

    private boolean jadualWujud(String t) {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM information_schema.tables "
                + "WHERE table_schema = current_schema() AND lower(table_name) = ?", Integer.class, t);
        return n != null && n > 0;
    }

    // ================================================================= versi migrasi
    public int versiSeterusnya() {
        int maks = 0;
        try {
            for (String v : jdbc.queryForList("SELECT version FROM flyway_schema_history WHERE version ~ '^[0-9]+$'", String.class)) {
                maks = Math.max(maks, Integer.parseInt(v));
            }
        } catch (Exception ignored) {
            // jadual sejarah tiada: guna folder sahaja
        }
        Path p = projekSah();
        if (p != null && Files.isDirectory(p.resolve("src/main/resources/db/migration"))) {
            try (Stream<Path> s = Files.list(p.resolve("src/main/resources/db/migration"))) {
                for (Path f : s.toList()) {
                    Matcher m = RE_FAIL_V.matcher(f.getFileName().toString());
                    if (m.matches()) maks = Math.max(maks, Integer.parseInt(m.group(1)));
                }
            } catch (IOException ignored) {
                // abaikan
            }
        }
        return maks + 1;
    }

    // ================================================================= import jadual sedia ada
    public record JadualInfo(String jadual, List<LajurForm> lajur, List<String> amaran, List<String> ralat) {}

    /** Baca struktur jadual yang sudah wujud. Lajur id dan audit tidak dimasukkan ke borang. */
    public JadualInfo importJadual(String input) {
        List<LajurForm> lajur = new ArrayList<>();
        List<String> amaran = new ArrayList<>();
        List<String> ralat = new ArrayList<>();
        String jadual = nz(input).toLowerCase();
        if (!RE_SNAKE.matcher(jadual).matches()) {
            ralat.add("Nama jadual mesti huruf kecil/nombor/_ (cth. produk).");
            return new JadualInfo(jadual, lajur, amaran, ralat);
        }
        if (SQL_RESERVED.contains(jadual)) {
            ralat.add("Nama jadual '" + jadual + "' ialah kata terpelihara SQL.");
            return new JadualInfo(jadual, lajur, amaran, ralat);
        }
        if (!jadualWujud(jadual)) {
            ralat.add("Jadual '" + jadual + "' tidak dijumpai dalam skema semasa.");
            return new JadualInfo(jadual, lajur, amaran, ralat);
        }
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT column_name, data_type, character_maximum_length, numeric_precision, numeric_scale, "
                        + "is_nullable, column_default, is_identity "
                        + "FROM information_schema.columns WHERE table_schema = current_schema() AND table_name = ? "
                        + "ORDER BY ordinal_position", jadual);
        Map<String, Map<String, Object>> ikutNama = new LinkedHashMap<>();
        for (Map<String, Object> r : rows) ikutNama.put(String.valueOf(r.get("column_name")), r);

        Map<String, Object> idKol = ikutNama.get("id");
        if (idKol == null) {
            ralat.add("Jadual '" + jadual + "' tiada lajur 'id'.");
        } else {
            String jenisId = String.valueOf(idKol.get("data_type")).toLowerCase();
            if (!"bigint".equals(jenisId)) {
                ralat.add("Lajur 'id' mesti BIGINT (dijumpai " + jenisId + ").");
            }
            boolean auto = idKol.get("column_default") != null
                    || "YES".equalsIgnoreCase(String.valueOf(idKol.get("is_identity")));
            if (!auto) ralat.add("Lajur 'id' mesti identity atau ada nilai lalai (sequence); jika tidak, simpanan akan gagal.");
        }
        for (String a : LAJUR_AUDIT_WAJIB) {
            Map<String, Object> k = ikutNama.get(a);
            if (k == null) {
                ralat.add("Jadual tiada lajur audit: " + a + ".");
                continue;
            }
            String dt = String.valueOf(k.get("data_type")).toLowerCase();
            boolean sah = a.startsWith("tarikh_")
                    ? "timestamp without time zone".equals(dt)
                    : "character varying".equals(dt) || "text".equals(dt);
            if (!sah) ralat.add("Lajur audit '" + a + "' jenis " + dt + " tidak sepadan dengan entiti.");
        }
        if (!ralat.isEmpty()) return new JadualInfo(jadual, lajur, amaran, ralat);

        Set<String> unik = new HashSet<>(jdbc.queryForList(
                "SELECT kcu.column_name FROM information_schema.table_constraints tc "
                        + "JOIN information_schema.key_column_usage kcu "
                        + "ON tc.constraint_name = kcu.constraint_name AND tc.table_schema = kcu.table_schema "
                        + "WHERE tc.table_schema = current_schema() AND tc.table_name = ? "
                        + "AND tc.constraint_type = 'UNIQUE'",
                String.class, jadual));
        Map<String, String[]> rujukanDb = new LinkedHashMap<>();
        try {
            for (Map<String, Object> r : jdbc.queryForList(
                    "SELECT kcu.column_name, ccu.table_name AS rujukan_jadual, ccu.column_name AS rujukan_lajur "
                            + "FROM information_schema.table_constraints tc "
                            + "JOIN information_schema.key_column_usage kcu "
                            + "ON tc.constraint_name = kcu.constraint_name AND tc.table_schema = kcu.table_schema "
                            + "JOIN information_schema.constraint_column_usage ccu "
                            + "ON tc.constraint_name = ccu.constraint_name AND tc.table_schema = ccu.table_schema "
                            + "WHERE tc.constraint_type = 'FOREIGN KEY' AND tc.table_schema = current_schema() "
                            + "AND tc.table_name = ?", jadual)) {
                rujukanDb.put(String.valueOf(r.get("column_name")), new String[]{
                        String.valueOf(r.get("rujukan_jadual")), String.valueOf(r.get("rujukan_lajur"))});
            }
        } catch (Exception ignored) {
            // Metadata FK tidak tersedia: lajur masih boleh diimport sebagai nombor biasa.
        }
        List<String> dilangkau = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            String nama = String.valueOf(r.get("column_name"));
            if (LAJUR_TERHAD.contains(nama)) continue;
            String dt = String.valueOf(r.get("data_type")).toLowerCase();
            boolean wajib = "NO".equalsIgnoreCase(String.valueOf(r.get("is_nullable")));
            boolean adaLalai = r.get("column_default") != null;
            LajurForm l = new LajurForm();
            l.setNama(nama);
            l.setLabel(tajuk(nama));
            l.setWajib(wajib);
            boolean disokong = true;
            switch (dt) {
                case "character varying" -> {
                    l.setJenis("STRING");
                    l.setPanjang(nombor(r.get("character_maximum_length"), 255));
                }
                case "text" -> l.setJenis("TEXT");
                case "integer" -> l.setJenis("INTEGER");
                case "bigint" -> l.setJenis("LONG");
                case "numeric" -> {
                    int presisi = Integer.parseInt(nombor(r.get("numeric_precision"), 12));
                    if (presisi > 38) {
                        disokong = false;
                    } else {
                        l.setJenis("DECIMAL");
                        l.setPanjang(presisi + "," + nombor(r.get("numeric_scale"), 0));
                    }
                }
                case "boolean" -> {
                    l.setJenis("BOOLEAN");
                    l.setWajib(false);
                }
                case "date" -> l.setJenis("DATE");
                case "timestamp without time zone" -> l.setJenis("DATETIME");
                default -> disokong = false;
            }
            if (!disokong) {
                if (wajib && !adaLalai) {
                    ralat.add("Lajur '" + nama + "' (" + dt + ") NOT NULL tanpa nilai lalai; tiada cara untuk mengisi nilai itu.");
                } else {
                    dilangkau.add(nama + " (" + dt + ")");
                }
                continue;
            }
            if (unik.contains(nama) && !"BOOLEAN".equals(l.getJenis()) && !"TEXT".equals(l.getJenis())) {
                l.setUnik(true);
            }
            String[] ruj = rujukanDb.get(nama);
            if (ruj != null && "LONG".equals(l.getJenis())) {
                l.setRujukanJadual(ruj[0]);
                l.setRujukanLajur(ruj[1]);
            }
            lajur.add(l);
        }
        int bil = 0;
        for (LajurForm l : lajur) {
            l.setPapar(bil < 6);
            l.setCari(bil < 3 && ("STRING".equals(l.getJenis()) || "TEXT".equals(l.getJenis())));
            bil++;
        }
        if (!dilangkau.isEmpty()) amaran.add("Lajur tidak disokong dilangkau: " + String.join(", ", dilangkau) + ".");
        if (lajur.isEmpty()) ralat.add("Tiada lajur yang boleh digunakan.");
        return new JadualInfo(jadual, lajur, amaran, ralat);
    }

    private static String nombor(Object nilai, int lalai) {
        return nilai instanceof Number n ? String.valueOf(n.intValue()) : String.valueOf(lalai);
    }

    // ================================================================= jana
    /** Andaian: sahkan(f) telah lulus (tiada ralat). */
    public List<GenFail> jana(GenForm f) {
        List<Kol> ks = new ArrayList<>();
        int no = 0;
        for (LajurForm c : f.getLajur()) ks.add(parseKol(c, null, ++no));
        if (ks.stream().noneMatch(Kol::papar)) {   // tiada yang ditanda: paparkan 6 lajur pertama
            List<Kol> baru = new ArrayList<>();
            for (int i = 0; i < ks.size(); i++) {
                Kol k = ks.get(i);
                baru.add(i < 6 ? new Kol(k.nama(), k.camel(), k.pascal(), k.label(), k.jenis(), k.jt(), k.wajib(),
                        k.unik(), true, k.cari(), k.panjang(), k.presisi(), k.skala()) : k);
            }
            ks = baru;
        }

        Map<String, LajurForm> rujukan = new LinkedHashMap<>();
        for (LajurForm c : f.getLajur()) {
            if (!nz(c.getRujukanJadual()).isEmpty() && "LONG".equals(nz(c.getJenis()))) {
                rujukan.put(camel(nz(c.getNama())), c);
            }
        }

        String e = f.getEntiti().trim();
        String pkg = pakej(e);
        String slug = kebab(e);
        int versi = f.getVersi() != null ? f.getVersi() : versiSeterusnya();
        String fMig = "V" + versi + "__modul_" + pkg + ".sql";

        Map<String, String> t = new LinkedHashMap<>();
        t.put("PKG", pkg);
        t.put("ENTITY", e);
        t.put("SLUG", slug);
        t.put("LABEL", f.getLabel().trim());
        t.put("TABLE", f.getJadual().trim());
        t.put("MIGRASI", fMig);
        t.put("API_NOTE", f.isApi() ? ", ApiController" : "");
        t.put("MIGRASI_NOTE", f.isJadualSedia()
                ? "Jadual `" + f.getJadual().trim() + "` sudah wujud; tiada CREATE TABLE dijana."
                : "Jadual dicipta oleh migrasi ini.");

        t.put("ENTITY_FIELDS", entityFields(ks));
        t.put("ENTITY_ACCESSORS", accessors(ks));
        t.put("REPO_METHODS", repoMethods(e, ks));
        t.put("FORM_FIELDS", formFields(ks));
        t.put("FORM_ACCESSORS", accessors(ks));
        t.put("SERVICE_CARI_BODY", cariBody(ks));
        t.put("SERVICE_UNIK_METHODS", unikMethods(e, ks));
        t.put("SERVICE_ASSIGN", assign(ks));
        t.put("SERVICE_TOFORM", toForm(ks));
        t.put("CONTROLLER_UNIK_CHECKS", controllerUnik(ks));
        t.put("LIST_HEAD", listHead(ks));
        t.put("LIST_CELLS", listCells(ks));
        t.put("LIST_COLSPAN", String.valueOf(ks.stream().filter(Kol::papar).count() + 6));
        t.put("FORM_INPUTS", formInputs(ks, rujukan));
        t.put("SERVICE_PILIHAN", servicePilihan(rujukan));
        t.put("CONTROLLER_PILIHAN", controllerPilihan(rujukan));
        t.put("SQL_COLUMNS", sqlColumns(ks));
        t.put("SQL_MENU", sqlMenu(f, slug));
        if (f.isApi()) {
            t.put("API_REQ_COMPONENTS", ks.stream().map(this::apiReq).collect(java.util.stream.Collectors.joining(", ")));
            t.put("API_RES_COMPONENTS", ks.stream().map(k -> k.jt() + " " + k.camel()).collect(java.util.stream.Collectors.joining(", ")));
            t.put("API_RES_ARGS", ks.stream().map(k -> "e." + k.pref() + k.pascal() + "()").collect(java.util.stream.Collectors.joining(", ")));
            t.put("API_FORM_ASSIGN", apiFormAssign(ks));
            t.put("API_UNIK_CHECKS", apiUnik(ks));
        }

        String javaDir = "src/main/java/com/samara/myapp/modul/" + pkg + "/";
        List<GenFail> out = new ArrayList<>();
        out.add(new GenFail(javaDir + e + ".java", isi("entity.java.tpl", t)));
        out.add(new GenFail(javaDir + e + "Repository.java", isi("repository.java.tpl", t)));
        out.add(new GenFail(javaDir + e + "Form.java", isi("form.java.tpl", t)));
        out.add(new GenFail(javaDir + e + "Service.java", isi("service.java.tpl", t)));
        out.add(new GenFail(javaDir + e + "Controller.java", isi("controller.java.tpl", t)));
        if (f.isApi()) out.add(new GenFail(javaDir + e + "ApiController.java", isi("api.java.tpl", t)));
        out.add(new GenFail(javaDir + "README-penjana.md", isi("readme.md.tpl", t)));
        out.add(new GenFail("src/test/java/com/samara/myapp/modul/" + pkg + "/" + e + "ControllerTest.java", isi("test.java.tpl", t)));
        out.add(new GenFail("src/main/resources/templates/modul/" + pkg + "/list.html", isi("list.html.tpl", t)));
        out.add(new GenFail("src/main/resources/templates/modul/" + pkg + "/form.html", isi("form.html.tpl", t)));
        if (!f.isJadualSedia()) {
            out.add(new GenFail("src/main/resources/db/migration/" + fMig, isi("migration.sql.tpl", t)));
        } else if (f.isMenu()) {
            // Jadual sudah wujud: migrasi hanya menambah menu dan capaian.
            out.add(new GenFail("src/main/resources/db/migration/" + fMig, isi("migration_sedia.sql.tpl", t)));
        }
        return out;
    }

    private String isi(String tpl, Map<String, String> t) {
        String s;
        try (var in = new ClassPathResource("penjana/" + tpl).getInputStream()) {
            s = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        for (Map.Entry<String, String> en : t.entrySet()) s = s.replace("@@" + en.getKey() + "@@", en.getValue());
        // Buang BOM dan normalkan hujung baris supaya javac menerima fail yang dijana.
        if (!s.isEmpty() && s.charAt(0) == '\uFEFF') s = s.substring(1);
        return s.replace("\r\n", "\n");
    }

    // ----------------------------------------------------------------- serpihan kod
    private String entityFields(List<Kol> ks) {
        StringBuilder sb = new StringBuilder();
        for (Kol k : ks) {
            sb.append("    @Column(name = \"").append(k.nama()).append('"');
            if (k.wajib() || "BOOLEAN".equals(k.jenis())) sb.append(", nullable = false");
            switch (k.jenis()) {
                case "STRING" -> sb.append(", length = ").append(k.panjang());
                case "TEXT" -> sb.append(", columnDefinition = \"text\"");
                case "DECIMAL" -> sb.append(", precision = ").append(k.presisi()).append(", scale = ").append(k.skala());
                default -> { }
            }
            if (k.unik()) sb.append(", unique = true");
            sb.append(")\n    private ").append(k.jt()).append(' ').append(k.camel()).append(";\n\n");
        }
        return sb.toString();
    }

    private String accessors(List<Kol> ks) {
        StringBuilder sb = new StringBuilder();
        for (Kol k : ks) {
            sb.append("    public ").append(k.jt()).append(' ').append(k.pref()).append(k.pascal())
              .append("() { return ").append(k.camel()).append("; }\n");
            sb.append("    public void set").append(k.pascal()).append('(').append(k.jt()).append(' ').append(k.camel())
              .append(") { this.").append(k.camel()).append(" = ").append(k.camel()).append("; }\n\n");
        }
        return sb.toString();
    }

    private String repoMethods(String e, List<Kol> ks) {
        StringBuilder sb = new StringBuilder();
        List<Kol> cari = ks.stream().filter(Kol::cari).toList();
        if (!cari.isEmpty()) {
            String where = cari.stream()
                    .map(k -> "lower(e." + k.camel() + ") like lower(concat('%', :q, '%'))")
                    .collect(java.util.stream.Collectors.joining(" or "));
            sb.append("    @Query(\"select e from ").append(e).append(" e where ").append(where).append("\")\n");
            sb.append("    Page<").append(e).append("> cari(@Param(\"q\") String q, Pageable pageable);\n\n");
        }
        for (Kol k : ks) {
            if (k.unik()) {
                sb.append("    Optional<").append(e).append("> findBy").append(k.pascal()).append('(')
                  .append(k.jt()).append(' ').append(k.camel()).append(");\n");
            }
        }
        return sb.toString();
    }

    private String formFields(List<Kol> ks) {
        StringBuilder sb = new StringBuilder();
        for (Kol k : ks) {
            switch (k.jenis()) {
                case "STRING" -> {
                    if (k.wajib()) sb.append("    @NotBlank(message = \"").append(k.label()).append(" wajib\")\n");
                    sb.append("    @Size(max = ").append(k.panjang()).append(", message = \"Maksimum ").append(k.panjang()).append(" aksara\")\n");
                }
                case "TEXT" -> { if (k.wajib()) sb.append("    @NotBlank(message = \"").append(k.label()).append(" wajib\")\n"); }
                case "DATE" -> {
                    if (k.wajib()) sb.append("    @NotNull(message = \"").append(k.label()).append(" wajib\")\n");
                    sb.append("    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)\n");
                }
                case "DATETIME" -> {
                    if (k.wajib()) sb.append("    @NotNull(message = \"").append(k.label()).append(" wajib\")\n");
                    sb.append("    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)\n");
                }
                case "BOOLEAN" -> { }
                default -> { if (k.wajib()) sb.append("    @NotNull(message = \"").append(k.label()).append(" wajib\")\n"); }
            }
            sb.append("    private ").append(k.jt()).append(' ').append(k.camel()).append(";\n\n");
        }
        return sb.toString();
    }

    private String cariBody(List<Kol> ks) {
        if (ks.stream().anyMatch(Kol::cari)) {
            return "        return q == null || q.isBlank() ? repo.findAll(p) : repo.cari(q.trim(), p);";
        }
        return "        return repo.findAll(p);";
    }

    private String unikMethods(String e, List<Kol> ks) {
        StringBuilder sb = new StringBuilder();
        for (Kol k : ks) {
            if (!k.unik()) continue;
            sb.append("\n    @Transactional(readOnly = true)\n");
            sb.append("    public boolean ").append(k.camel()).append("Wujud(").append(k.jt()).append(" nilai, Long exceptId) {\n");
            sb.append("        return repo.findBy").append(k.pascal()).append("(nilai).map(x -> !x.getId().equals(exceptId)).orElse(false);\n");
            sb.append("    }\n");
        }
        return sb.toString();
    }

    private String assign(List<Kol> ks) {
        StringBuilder sb = new StringBuilder();
        for (Kol k : ks) {
            String v = "f." + k.pref() + k.pascal() + "()";
            if ("STRING".equals(k.jenis()) || "TEXT".equals(k.jenis())) v = "t(" + v + ")";
            sb.append("        e.set").append(k.pascal()).append('(').append(v).append(");\n");
        }
        return sb.toString();
    }

    private String toForm(List<Kol> ks) {
        StringBuilder sb = new StringBuilder();
        for (Kol k : ks) {
            sb.append("        f.set").append(k.pascal()).append("(e.").append(k.pref()).append(k.pascal()).append("());\n");
        }
        return sb.toString();
    }

    private String controllerUnik(List<Kol> ks) {
        StringBuilder sb = new StringBuilder();
        for (Kol k : ks) {
            if (!k.unik()) continue;
            sb.append("        if (form.get").append(k.pascal()).append("() != null && service.").append(k.camel())
              .append("Wujud(form.get").append(k.pascal()).append("(), form.getId())) {\n");
            sb.append("            br.rejectValue(\"").append(k.camel()).append("\", \"dup\", \"").append(k.label()).append(" sudah digunakan\");\n");
            sb.append("        }\n");
        }
        return sb.toString();
    }

    private String listHead(List<Kol> ks) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (Kol k : ks) {
            if (!k.papar()) continue;
            // Lajur ke-4 dan seterusnya disembunyi pada skrin kecil (Fasa 2).
            sb.append("            <th").append(i >= 3 ? " class=\"d-none d-lg-table-cell\"" : "").append(">")
              .append(k.label()).append("</th>\n");
            i++;
        }
        return sb.toString();
    }

    private String listCells(List<Kol> ks) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (Kol k : ks) {
            if (!k.papar()) continue;
            String c = k.camel();
            String cls = i >= 3 ? " class=\"d-none d-lg-table-cell\"" : "";
            i++;
            sb.append("            ");
            switch (k.jenis()) {
                case "BOOLEAN" -> sb.append("<td").append(cls).append("><span class=\"badge\" th:classappend=\"${e.").append(c)
                        .append("} ? 'text-bg-success' : 'text-bg-secondary'\" th:text=\"${e.").append(c)
                        .append("} ? 'Ya' : 'Tidak'\"></span></td>");
                case "DATE" -> sb.append("<td").append(cls).append(" th:text=\"${#temporals.format(e.").append(c).append(", 'dd/MM/yyyy')}\"></td>");
                case "DATETIME" -> sb.append("<td").append(cls).append(" th:text=\"${#temporals.format(e.").append(c).append(", 'dd/MM/yyyy HH:mm')}\"></td>");
                default -> sb.append("<td").append(cls).append(" th:text=\"${e.").append(c).append("}\"></td>");
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /** Pilihan menu turun untuk lajur kunci asing. */
    private String servicePilihan(Map<String, LajurForm> rujukan) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, LajurForm> en : rujukan.entrySet()) {
            LajurForm r = en.getValue();
            String jadual = nz(r.getRujukanJadual());
            if (!RE_SNAKE.matcher(jadual).matches()) continue;
            String label = lajurLabel(jadual);
            String sql = "select id, " + label + " as label from " + jadual + " order by " + label + " limit 500";
            sb.append("\n    @Transactional(readOnly = true)\n")
              .append("    public java.util.List<java.util.Map<String, Object>> pilihan").append(pascal(en.getKey()))
              .append("() {\n")
              .append("        return jdbc.queryForList(\"").append(sql).append("\");\n")
              .append("    }\n");
        }
        return sb.toString();
    }

    /** Atribut model untuk setiap pilihan menu turun. */
    private String controllerPilihan(Map<String, LajurForm> rujukan) {
        StringBuilder sb = new StringBuilder();
        for (String camel : rujukan.keySet()) {
            sb.append("        m.addAttribute(\"pilihan").append(pascal(camel)).append("\", service.pilihan")
              .append(pascal(camel)).append("());\n");
        }
        return sb.toString();
    }

    /** Lajur teks pertama jadual rujukan untuk dipaparkan dalam senarai pilihan. */
    private String lajurLabel(String jadual) {
        if (jdbc == null) return "id";
        try {
            List<String> kol = jdbc.queryForList("SELECT column_name FROM information_schema.columns "
                    + "WHERE table_schema = current_schema() AND table_name = ? "
                    + "AND data_type IN ('character varying', 'text') "
                    + "AND column_name NOT IN ('id_daftar', 'id_kemaskini') "
                    + "ORDER BY ordinal_position LIMIT 1", String.class, jadual);
            return kol.isEmpty() ? "id" : kol.get(0);
        } catch (Exception e) {
            return "id";
        }
    }

    private String formInputs(List<Kol> ks, Map<String, LajurForm> rujukan) {
        StringBuilder sb = new StringBuilder();
        for (Kol k : ks) {
            String c = k.camel();
            if (rujukan.containsKey(c) && "LONG".equals(k.jenis())) {
                sb.append("        <div class=\"mb-3\">\n")
                  .append("          <label class=\"form-label\">").append(k.label())
                  .append(k.wajib() ? " <span class=\"text-danger\">*</span>" : "").append("</label>\n")
                  .append("          <select th:field=\"*{").append(c).append("}\" class=\"form-select\" th:errorclass=\"is-invalid\">\n")
                  .append("            <option value=\"\">-- Pilih --</option>\n")
                  .append("            <option th:each=\"o : ${pilihan").append(k.pascal())
                  .append("}\" th:value=\"${o.id}\" th:text=\"${o.label}\"></option>\n")
                  .append("          </select>\n")
                  .append("          <div class=\"invalid-feedback\" th:errors=\"*{").append(c).append("}\"></div>\n")
                  .append("        </div>\n");
                continue;
            }
            if ("BOOLEAN".equals(k.jenis())) {
                sb.append("        <div class=\"form-check mb-3\">\n")
                  .append("          <input type=\"checkbox\" th:field=\"*{").append(c).append("}\" class=\"form-check-input\">\n")
                  .append("          <label class=\"form-check-label\" th:for=\"${#ids.prev('").append(c).append("')}\">").append(k.label()).append("</label>\n")
                  .append("        </div>\n");
                continue;
            }
            String input;
            switch (k.jenis()) {
                case "TEXT" -> input = "<textarea th:field=\"*{" + c + "}\" rows=\"4\" class=\"form-control\" th:errorclass=\"is-invalid\"></textarea>";
                case "DATE" -> input = tag(c, "date", "");
                case "DATETIME" -> input = tag(c, "datetime-local", "");
                case "INTEGER", "LONG" -> input = tag(c, "number", "");
                case "DECIMAL" -> input = tag(c, "number", " step=\"any\"");
                default -> input = tag(c, "text", " maxlength=\"" + k.panjang() + "\"");
            }
            sb.append("        <div class=\"mb-3\">\n")
              .append("          <label class=\"form-label\">").append(k.label()).append(k.wajib() ? " <span class=\"text-danger\">*</span>" : "").append("</label>\n")
              .append("          ").append(input).append('\n')
              .append("          <div class=\"invalid-feedback\" th:errors=\"*{").append(c).append("}\"></div>\n")
              .append("        </div>\n");
        }
        return sb.toString();
    }

    private String tag(String c, String type, String extra) {
        return "<input type=\"" + type + "\" th:field=\"*{" + c + "}\" class=\"form-control\" th:errorclass=\"is-invalid\"" + extra + ">";
    }

    private String sqlColumns(List<Kol> ks) {
        StringBuilder sb = new StringBuilder();
        for (Kol k : ks) sb.append("    ").append(k.nama()).append(' ').append(k.sql()).append(",\n");
        return sb.toString();
    }

    private String sqlMenu(GenForm f, String slug) {
        if (!f.isMenu()) return "-- Menu tidak dijana (pilihan 'Cipta menu' tidak dipilih).";
        String induk = nz(f.getIndukKod()).isEmpty() ? "NULL"
                : "(SELECT id FROM modul WHERE kod = '" + f.getIndukKod().trim() + "')";
        String kod = f.getKodModul().trim();
        return "INSERT INTO modul (kod, keterangan, susunan, id_modul, url, ikon, id_daftar, tarikh_daftar)\n"
                + "VALUES ('" + kod + "', '" + f.getLabel().trim() + "', " + f.getSusunan() + ", " + induk
                + ", '/admin/" + slug + "', '" + f.getIkon().trim() + "', 'SYSTEM', now());\n\n"
                + "INSERT INTO capaian_modul (id_modul, id_peranan, id_daftar, tarikh_daftar)\n"
                + "SELECT m.id, r.id, 'SYSTEM', now() FROM modul m CROSS JOIN peranan r\n"
                + "WHERE r.kod = 'ADMIN' AND m.kod = '" + kod + "';";
    }

    private String apiReq(Kol k) {
        String ann = switch (k.jenis()) {
            case "STRING" -> (k.wajib() ? "@NotBlank " : "") + "@Size(max = " + k.panjang() + ") ";
            case "TEXT" -> k.wajib() ? "@NotBlank " : "";
            case "BOOLEAN" -> "";
            default -> k.wajib() ? "@NotNull " : "";
        };
        return ann + k.jt() + " " + k.camel();
    }

    private String apiFormAssign(List<Kol> ks) {
        StringBuilder sb = new StringBuilder();
        for (Kol k : ks) sb.append("        f.set").append(k.pascal()).append("(r.").append(k.camel()).append("());\n");
        return sb.toString();
    }

    private String apiUnik(List<Kol> ks) {
        StringBuilder sb = new StringBuilder();
        for (Kol k : ks) {
            if (!k.unik()) continue;
            sb.append("        if (r.").append(k.camel()).append("() != null && service.").append(k.camel())
              .append("Wujud(r.").append(k.camel()).append("(), id))\n");
            sb.append("            throw new ResponseStatusException(HttpStatus.CONFLICT, \"").append(k.label()).append(" sudah digunakan\");\n");
        }
        return sb.toString();
    }

    // ================================================================= output
    public byte[] zip(List<GenFail> fail, String pkg) {
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream(); ZipOutputStream z = new ZipOutputStream(bos)) {
            for (GenFail g : fail) {
                z.putNextEntry(new ZipEntry("modul-" + pkg + "/" + g.path()));
                z.write(g.content().getBytes(StandardCharsets.UTF_8));
                z.closeEntry();
            }
            z.finish();
            return bos.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Tulis terus ke projek. Tidak menulis ganti fail sedia ada; batal keseluruhan jika ada konflik. */
    public void tulis(List<GenFail> fail) {
        if (!aktif) throw new IllegalStateException("Penulisan terus dimatikan (app.generator.enabled=false). Gunakan muat turun ZIP.");
        Path root = projekSah();
        if (root == null) throw new IllegalStateException("app.generator.project-dir tidak sah (mesti folder projek yang mengandungi pom.xml).");

        List<Path> sasaran = new ArrayList<>();
        List<String> konflik = new ArrayList<>();
        for (GenFail g : fail) {
            Path p = root.resolve(g.path()).normalize();
            if (!p.startsWith(root)) throw new IllegalStateException("Laluan tidak sah: " + g.path());
            if (Files.exists(p)) konflik.add(g.path());
            sasaran.add(p);
        }
        if (!konflik.isEmpty()) throw new IllegalStateException("Fail sudah wujud (tiada apa ditulis): " + String.join(", ", konflik));
        try {
            for (int i = 0; i < fail.size(); i++) {
                Files.createDirectories(sasaran.get(i).getParent());
                Files.writeString(sasaran.get(i), fail.get(i).content(), StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String ddlKepadaPetunjuk() { return "Contoh: CREATE TABLE produk (nama VARCHAR(100) NOT NULL, harga NUMERIC(12,2), aktif BOOLEAN);"; }

    // ================================================================= utiliti nama
    public static String pakej(String entiti) { return entiti.toLowerCase(); }

    public static String kebab(String entiti) {
        return entiti.replaceAll("([a-z0-9])([A-Z])", "$1-$2").toLowerCase();
    }

    static String camel(String snake) {
        String p = pascal(snake);
        return Character.toLowerCase(p.charAt(0)) + p.substring(1);
    }

    static String pascal(String snake) {
        StringBuilder sb = new StringBuilder();
        for (String s : snake.split("_")) {
            if (s.isEmpty()) continue;
            sb.append(Character.toUpperCase(s.charAt(0))).append(s.substring(1));
        }
        return sb.toString();
    }

    static String tajuk(String snake) {
        StringBuilder sb = new StringBuilder();
        for (String s : snake.split("_")) {
            if (s.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(s.charAt(0))).append(s.substring(1));
        }
        return sb.toString();
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
