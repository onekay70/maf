package com.samara.myapp.penjana;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parser CREATE TABLE ringkas (PostgreSQL) untuk mengisi borang penjana. Bukan parser SQL penuh. */
public final class DdlParser {
    private DdlParser() {}

    public record Hasil(String jadual, List<LajurForm> lajur, List<String> amaran, List<String> ralat) {}

    private static final Pattern CREATE = Pattern.compile(
            "create\\s+table\\s+(?:if\\s+not\\s+exists\\s+)?(?:\"?\\w+\"?\\.)?\"?(\\w+)\"?\\s*\\(", Pattern.CASE_INSENSITIVE);
    private static final Pattern KEKANGAN = Pattern.compile(
            "\\b(not\\s+null|null|default|primary\\s+key|unique|references|check|generated|constraint|collate)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern JENIS = Pattern.compile(
            "^([a-z][a-z0-9]*(?:\\s+[a-z][a-z0-9]*)*?)\\s*(?:\\(\\s*(\\d+)\\s*(?:,\\s*(\\d+))?\\s*\\))?(?:\\s+with(?:out)?\\s+time\\s+zone)?$",
            Pattern.CASE_INSENSITIVE);
    private static final Set<String> ABAIKAN_NAMA = Set.of("id", "id_daftar", "tarikh_daftar", "id_kemaskini", "tarikh_kemaskini");
    private static final Pattern FK_LAJUR = Pattern.compile(
            "references\\s+\"?(\\w+)\"?\\s*\\(\\s*\"?(\\w+)\"?\\s*\\)", Pattern.CASE_INSENSITIVE);
    private static final Pattern FK_JADUAL = Pattern.compile(
            "foreign\\s+key\\s*\\(\\s*\"?(\\w+)\"?\\s*\\)\\s*references\\s+\"?(\\w+)\"?\\s*\\(\\s*\"?(\\w+)\"?\\s*\\)",
            Pattern.CASE_INSENSITIVE);
    private static final Set<String> PERMULAAN_KEKANGAN = Set.of(
            "primary", "foreign", "constraint", "unique", "check", "index", "key", "like", "exclude");

    public static Hasil parse(String ddl) {
        List<LajurForm> lajur = new ArrayList<>();
        List<String> amaran = new ArrayList<>();
        List<String> ralat = new ArrayList<>();
        if (ddl == null || ddl.isBlank()) {
            ralat.add("DDL kosong.");
            return new Hasil(null, lajur, amaran, ralat);
        }
        String s = ddl.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("--[^\\r\\n]*", " ");
        Matcher m = CREATE.matcher(s);
        if (!m.find()) {
            ralat.add("Tidak menjumpai pernyataan CREATE TABLE.");
            return new Hasil(null, lajur, amaran, ralat);
        }
        String jadual = m.group(1).toLowerCase();
        int mula = m.end();
        int dalam = 1, i = mula;
        for (; i < s.length() && dalam > 0; i++) {
            char c = s.charAt(i);
            if (c == '(') dalam++;
            else if (c == ')') dalam--;
        }
        if (dalam != 0) {
            ralat.add("Kurungan CREATE TABLE tidak seimbang.");
            return new Hasil(jadual, lajur, amaran, ralat);
        }
        String badan = s.substring(mula, i - 1);

        // Kunci asing peringkat jadual: FOREIGN KEY (lajur) REFERENCES jadual(lajur)
        // Dibaca dahulu supaya lajur yang disebut lebih awal tetap mendapat rujukan.
        Map<String, String[]> fkJadual = new LinkedHashMap<>();
        for (String item : bahagi(badan)) {
            String it = item.trim();
            if (it.isEmpty()) continue;
            String pertama = it.split("\\s+")[0].replace("\"", "").toLowerCase();
            if (!"foreign".equals(pertama) && !"constraint".equals(pertama)) continue;
            Matcher fk = FK_JADUAL.matcher(it);
            if (fk.find()) {
                String lajurFk = fk.group(1).trim().replace("\"", "").toLowerCase();
                fkJadual.put(lajurFk, new String[]{fk.group(2).toLowerCase(), fk.group(3).toLowerCase()});
            }
        }

        for (String item : bahagi(badan)) {
            String it = item.trim();
            if (it.isEmpty()) continue;
            String pertama = it.split("\\s+")[0].replace("\"", "").toLowerCase();
            if (PERMULAAN_KEKANGAN.contains(pertama)) {
                Matcher fk = FK_JADUAL.matcher(it);
                if (("foreign".equals(pertama) || "constraint".equals(pertama)) && fk.find()) {
                    String lajurFk = fk.group(1).trim().replace("\"", "").toLowerCase();
                    amaran.add("Kunci asing " + lajurFk + " → " + fk.group(2) + "(" + fk.group(3) + ") dibaca.");
                } else {
                    amaran.add("Kekangan dilangkau: " + ringkas(it));
                }
                continue;
            }
            String nama = pertama;
            String baki = it.substring(it.indexOf(it.split("\\s+")[0]) + it.split("\\s+")[0].length()).trim();
            if (ABAIKAN_NAMA.contains(nama)) {
                amaran.add("Lajur '" + nama + "' dilangkau (dijana automatik).");
                continue;
            }
            Matcher k = KEKANGAN.matcher(baki);
            String jenisTeks = (k.find() ? baki.substring(0, k.start()) : baki).trim();
            String kekangan = baki.substring(jenisTeks.length()).toLowerCase();

            Matcher jm = JENIS.matcher(jenisTeks);
            if (!jm.matches()) {
                ralat.add("Tidak dapat memahami jenis lajur '" + nama + "': " + jenisTeks);
                continue;
            }
            String dasar = jm.group(1).toLowerCase().replaceAll("\\s+", " ");
            String a = jm.group(2), b = jm.group(3);

            LajurForm l = new LajurForm();
            l.setNama(nama);
            l.setLabel(tajuk(nama));
            switch (dasar) {
                case "varchar", "character varying", "char", "character", "bpchar", "nvarchar" -> {
                    l.setJenis("STRING");
                    l.setPanjang(a == null ? "255" : a);
                }
                case "text", "clob" -> l.setJenis("TEXT");
                case "int", "integer", "int4", "smallint", "int2", "serial", "smallserial" -> l.setJenis("INTEGER");
                case "bigint", "int8", "bigserial" -> l.setJenis("LONG");
                case "numeric", "decimal", "number" -> {
                    l.setJenis("DECIMAL");
                    l.setPanjang((a == null ? "12" : a) + "," + (b == null ? "2" : b));
                }
                case "boolean", "bool", "bit" -> l.setJenis("BOOLEAN");
                case "date" -> l.setJenis("DATE");
                case "timestamp", "timestamptz", "datetime" -> l.setJenis("DATETIME");
                default -> {
                    ralat.add("Jenis tidak disokong untuk lajur '" + nama + "': " + dasar);
                    continue;
                }
            }
            l.setWajib(!"BOOLEAN".equals(l.getJenis())
                    && (kekangan.contains("not null") || kekangan.contains("primary key")));
            l.setUnik(kekangan.contains("unique") && !"BOOLEAN".equals(l.getJenis()) && !"TEXT".equals(l.getJenis()));
            Matcher fk = FK_LAJUR.matcher(it);
            if (fk.find()) {
                l.setRujukanJadual(fk.group(1).toLowerCase());
                l.setRujukanLajur(fk.group(2).toLowerCase());
            } else if (fkJadual.containsKey(nama)) {
                String[] r = fkJadual.get(nama);
                l.setRujukanJadual(r[0]);
                l.setRujukanLajur(r[1]);
            }
            lajur.add(l);
        }

        int bil = 0;
        for (LajurForm l : lajur) {
            l.setPapar(bil < 6);
            l.setCari("STRING".equals(l.getJenis()) && bil < 3);
            bil++;
        }
        if (lajur.isEmpty() && ralat.isEmpty()) ralat.add("Tiada lajur yang boleh digunakan.");
        return new Hasil(jadual, lajur, amaran, ralat);
    }

    /** Pecah mengikut koma pada tahap kurungan 0. */
    private static List<String> bahagi(String badan) {
        List<String> hasil = new ArrayList<>();
        int dalam = 0, mula = 0;
        for (int i = 0; i < badan.length(); i++) {
            char c = badan.charAt(i);
            if (c == '(') dalam++;
            else if (c == ')') dalam--;
            else if (c == ',' && dalam == 0) {
                hasil.add(badan.substring(mula, i));
                mula = i + 1;
            }
        }
        hasil.add(badan.substring(mula));
        return hasil;
    }

    private static String tajuk(String snake) {
        StringBuilder sb = new StringBuilder();
        for (String p : snake.split("_")) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.toString();
    }

    private static String ringkas(String s) {
        String x = s.replaceAll("\\s+", " ");
        return x.length() > 60 ? x.substring(0, 60) + "..." : x;
    }
}
