package com.example.myapp.generator;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Table;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Penjana CRUD: membaca struktur jadual (JDBC metadata) dan menjana fail Entity, Repository, Service,
 * Form, Controller, templat Thymeleaf dan SQL menu dalam satu ZIP. Kod dijana TIDAK boleh dimuat ke aplikasi
 * yang sedang berjalan: salin ke projek, kemudian bina semula / mulakan semula.
 */
@Service
public class PenjanaService {
    public record JadualInfo(String nama, boolean sudahAdaEntiti) {}

    public static class KolumCfg {
        private String nama;        // nama lajur DB
        private String medan;       // nama medan Java
        private String jenisSql;
        private String jenisJava;   // null = tidak disokong
        private int saiz;
        private boolean nullable;
        private boolean pk;
        private String label;
        private boolean senarai;
        private boolean carian;
        private boolean borang;
        private boolean wajib;
        private String jenisBorang; // text|textarea|number|date|datetime-local|check

        public String getNama() { return nama; }
        public void setNama(String v) { this.nama = v; }
        public String getMedan() { return medan; }
        public void setMedan(String v) { this.medan = v; }
        public String getJenisSql() { return jenisSql; }
        public void setJenisSql(String v) { this.jenisSql = v; }
        public String getJenisJava() { return jenisJava; }
        public void setJenisJava(String v) { this.jenisJava = v; }
        public int getSaiz() { return saiz; }
        public void setSaiz(int v) { this.saiz = v; }
        public boolean isNullable() { return nullable; }
        public void setNullable(boolean v) { this.nullable = v; }
        public boolean isPk() { return pk; }
        public void setPk(boolean v) { this.pk = v; }
        public String getLabel() { return label; }
        public void setLabel(String v) { this.label = v; }
        public boolean isSenarai() { return senarai; }
        public void setSenarai(boolean v) { this.senarai = v; }
        public boolean isCarian() { return carian; }
        public void setCarian(boolean v) { this.carian = v; }
        public boolean isBorang() { return borang; }
        public void setBorang(boolean v) { this.borang = v; }
        public boolean isWajib() { return wajib; }
        public void setWajib(boolean v) { this.wajib = v; }
        public String getJenisBorang() { return jenisBorang; }
        public void setJenisBorang(String v) { this.jenisBorang = v; }
        public boolean isDisokong() { return jenisJava != null; }
    }

    public static class Konfigurasi {
        private String jadual;
        private String entiti;
        private String laluan;
        private String labelMenu;
        private String pakej = "com.example.myapp";
        private boolean auditable;
        private List<KolumCfg> cols = new ArrayList<>();
        private String ralat;

        public String getJadual() { return jadual; }
        public void setJadual(String v) { this.jadual = v; }
        public String getEntiti() { return entiti; }
        public void setEntiti(String v) { this.entiti = v; }
        public String getLaluan() { return laluan; }
        public void setLaluan(String v) { this.laluan = v; }
        public String getLabelMenu() { return labelMenu; }
        public void setLabelMenu(String v) { this.labelMenu = v; }
        public String getPakej() { return pakej; }
        public void setPakej(String v) { this.pakej = v; }
        public boolean isAuditable() { return auditable; }
        public void setAuditable(boolean v) { this.auditable = v; }
        public List<KolumCfg> getCols() { return cols; }
        public void setCols(List<KolumCfg> v) { this.cols = v; }
        public String getRalat() { return ralat; }
        public void setRalat(String v) { this.ralat = v; }
    }

    private static final Set<String> AUDIT = Set.of("id_daftar", "tarikh_daftar", "id_kemaskini", "tarikh_kemaskini");
    private static final Set<String> ABAI = Set.of("flyway_schema_history");

    private final DataSource ds;
    @PersistenceContext
    private EntityManager em;

    public PenjanaService(DataSource ds) { this.ds = ds; }

    // ------------------------------------------------------------ metadata
    public List<JadualInfo> senaraiJadual() {
        Set<String> adaEntiti = em.getMetamodel().getEntities().stream()
                .map(e -> e.getJavaType().getAnnotation(Table.class))
                .filter(Objects::nonNull).map(Table::name).collect(Collectors.toSet());
        List<JadualInfo> out = new ArrayList<>();
        try (Connection c = ds.getConnection();
             ResultSet rs = c.getMetaData().getTables(null, c.getSchema(), "%", new String[]{"TABLE"})) {
            while (rs.next()) {
                String n = rs.getString("TABLE_NAME");
                if (!ABAI.contains(n)) out.add(new JadualInfo(n, adaEntiti.contains(n)));
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        out.sort(Comparator.comparing(JadualInfo::nama));
        return out;
    }

    public Konfigurasi bina(String jadual) {
        if (senaraiJadual().stream().noneMatch(j -> j.nama().equals(jadual))) {
            throw new IllegalArgumentException("Jadual tidak dijumpai: " + jadual);
        }
        Konfigurasi cfg = new Konfigurasi();
        cfg.setJadual(jadual);
        String asas = pascal(jadual);
        cfg.setEntiti(asas);
        cfg.setLaluan(jadual.replace('_', '-'));
        cfg.setLabelMenu(tajuk(jadual));

        try (Connection c = ds.getConnection()) {
            DatabaseMetaData md = c.getMetaData();
            String schema = c.getSchema();
            Set<String> pk = new HashSet<>();
            try (ResultSet rs = md.getPrimaryKeys(null, schema, jadual)) {
                while (rs.next()) pk.add(rs.getString("COLUMN_NAME"));
            }
            Set<String> semuaNama = new HashSet<>();
            List<KolumCfg> cols = new ArrayList<>();
            try (ResultSet rs = md.getColumns(null, schema, jadual, "%")) {
                while (rs.next()) {
                    String nama = rs.getString("COLUMN_NAME");
                    semuaNama.add(nama);
                    if (AUDIT.contains(nama)) continue;
                    KolumCfg k = new KolumCfg();
                    k.setNama(nama);
                    k.setMedan(camel(nama));
                    k.setJenisSql(rs.getString("TYPE_NAME").toLowerCase());
                    k.setSaiz(rs.getInt("COLUMN_SIZE"));
                    k.setNullable(rs.getInt("NULLABLE") != DatabaseMetaData.columnNoNulls);
                    k.setPk(pk.contains(nama));
                    k.setJenisJava(petaJava(k.getJenisSql()));
                    k.setLabel(tajuk(nama));
                    boolean teks = "String".equals(k.getJenisJava());
                    k.setSenarai(k.isDisokong());
                    k.setCarian(teks && !k.isPk() && k.getSaiz() < 2000);
                    k.setBorang(k.isDisokong() && !k.isPk());
                    k.setWajib(!k.isNullable());
                    k.setJenisBorang(jenisBorangLalai(k));
                    cols.add(k);
                }
            }
            cfg.setAuditable(semuaNama.containsAll(AUDIT));
            cfg.setCols(cols);

            List<KolumCfg> pks = cols.stream().filter(KolumCfg::isPk).toList();
            if (pks.size() != 1 || !"id".equals(pks.get(0).getNama())
                    || !(Set.of("Long", "Integer").contains(pks.get(0).getJenisJava()))) {
                cfg.setRalat("Penjana hanya menyokong jadual dengan satu kunci primer bernama 'id' (bigint/integer).");
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return cfg;
    }

    // ------------------------------------------------------------ penjanaan
    public byte[] jana(Konfigurasi c) {
        Konfigurasi asas = bina(c.getJadual());          // sahkan jadual & ambil metadata sebenar
        if (asas.getRalat() != null) throw new IllegalArgumentException(asas.getRalat());
        if (!c.getEntiti().matches("[A-Z][A-Za-z0-9]*")) throw new IllegalArgumentException("Nama entiti tidak sah");
        if (!c.getLaluan().matches("[a-z0-9]+(-[a-z0-9]+)*")) throw new IllegalArgumentException("Laluan URL tidak sah");
        if (!c.getPakej().matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)*")) throw new IllegalArgumentException("Pakej tidak sah");

        // Gabung: metadata (sumber kebenaran untuk jenis/nama) + pilihan pengguna (label, paparan)
        Map<String, KolumCfg> pilihan = new HashMap<>();
        for (KolumCfg k : c.getCols()) if (k.getNama() != null) pilihan.put(k.getNama(), k);
        for (KolumCfg k : asas.getCols()) {
            KolumCfg p = pilihan.get(k.getNama());
            if (p == null) continue;
            if (p.getLabel() != null && !p.getLabel().isBlank()) k.setLabel(p.getLabel().trim().replaceAll("[\"'<>\\\\]", ""));
            k.setSenarai(p.isSenarai());
            k.setCarian(p.isCarian());
            k.setBorang(p.isBorang() && !k.isPk());
            k.setWajib(p.isWajib() || !k.isNullable());
            if (p.getJenisBorang() != null && Set.of("text", "textarea", "number", "date", "datetime-local", "check").contains(p.getJenisBorang())) {
                k.setJenisBorang(p.getJenisBorang());
            }
        }
        asas.setEntiti(c.getEntiti());
        asas.setLaluan(c.getLaluan());
        asas.setPakej(c.getPakej());
        asas.setLabelMenu(c.getLabelMenu() == null || c.getLabelMenu().isBlank()
                ? tajuk(c.getJadual()) : c.getLabelMenu().trim().replaceAll("[\"'<>\\\\]", ""));

        String pk = c.getPakej().replace('.', '/');
        String e = asas.getEntiti();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(bos, StandardCharsets.UTF_8)) {
            tambah(z, "src/main/java/" + pk + "/domain/" + e + ".java", JanaKod.entiti(asas));
            tambah(z, "src/main/java/" + pk + "/repo/" + e + "Repository.java", JanaKod.repo(asas));
            tambah(z, "src/main/java/" + pk + "/service/" + e + "Service.java", JanaKod.service(asas));
            tambah(z, "src/main/java/" + pk + "/web/" + e + "Form.java", JanaKod.form(asas));
            tambah(z, "src/main/java/" + pk + "/web/" + e + "Controller.java", JanaKod.controller(asas));
            tambah(z, "src/main/resources/templates/" + asas.getLaluan() + "/list.html", JanaKod.senaraiHtml(asas));
            tambah(z, "src/main/resources/templates/" + asas.getLaluan() + "/form.html", JanaKod.borangHtml(asas));
            tambah(z, "src/main/resources/db/migration/V999__menu_" + asas.getLaluan().replace('-', '_') + ".sql", JanaKod.menuSql(asas));
            tambah(z, "BACA-SAYA.txt", JanaKod.bacaSaya(asas));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return bos.toByteArray();
    }

    private void tambah(ZipOutputStream z, String nama, String isi) throws IOException {
        z.putNextEntry(new ZipEntry(nama));
        z.write(isi.getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
    }

    // ------------------------------------------------------------ pembantu
    static String petaJava(String sql) {
        return switch (sql) {
            case "varchar", "bpchar", "text", "citext" -> "String";
            case "int4", "serial" -> "Integer";
            case "int2", "smallserial" -> "Short";
            case "int8", "bigserial" -> "Long";
            case "numeric", "decimal" -> "BigDecimal";
            case "float8", "float4" -> "Double";
            case "bool" -> "Boolean";
            case "date" -> "LocalDate";
            case "timestamp", "timestamptz" -> "LocalDateTime";
            default -> null;
        };
    }

    static String jenisBorangLalai(KolumCfg k) {
        String j = k.getJenisJava();
        if (j == null) return "text";
        return switch (j) {
            case "String" -> ("text".equals(k.getJenisSql()) || k.getSaiz() > 255) ? "textarea" : "text";
            case "Integer", "Long", "Short", "BigDecimal", "Double" -> "number";
            case "LocalDate" -> "date";
            case "LocalDateTime" -> "datetime-local";
            case "Boolean" -> "check";
            default -> "text";
        };
    }

    static String camel(String s) {
        StringBuilder sb = new StringBuilder();
        boolean up = false;
        for (char ch : s.toCharArray()) {
            if (ch == '_') { up = true; continue; }
            sb.append(up ? Character.toUpperCase(ch) : ch);
            up = false;
        }
        return sb.toString();
    }

    static String pascal(String s) {
        String c = camel(s);
        return c.isEmpty() ? c : Character.toUpperCase(c.charAt(0)) + c.substring(1);
    }

    static String tajuk(String s) {
        return Arrays.stream(s.split("_")).filter(p -> !p.isEmpty())
                .map(p -> Character.toUpperCase(p.charAt(0)) + p.substring(1))
                .collect(Collectors.joining(" "));
    }
}
