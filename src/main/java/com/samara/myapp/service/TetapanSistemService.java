package com.samara.myapp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Suis fungsi: nilai dalam DB (jadual tetapan_sistem, cache 30 saat) DAN pintu keselamatan dalam yml.
 * Sesuatu fungsi hanya AKTIF jika (1) tidak dikunci mati oleh app.fitur.paksa-mati dan (2) nilai DB = YA.
 * Jika DB tidak dapat dibaca, fungsi dianggap mati (fail-closed).
 */
@Service
public class TetapanSistemService {
    private static final Logger log = LoggerFactory.getLogger(TetapanSistemService.class);

    public enum Fitur {
        PENJANA("PENJANA_AKTIF", "penjana", "Penjana CRUD", "Skrin /admin/penjana (jana kod modul)."),
        SWAGGER("SWAGGER_AKTIF", "swagger", "Swagger / OpenAPI", "Dokumentasi API (/swagger-ui, /v3/api-docs)."),
        SOKONGAN("SOKONGAN_AKTIF", "sokongan", "Sokongan Pengguna", "Skrin sokongan / bertindak bagi pihak pengguna.");

        private final String kod, kunci, label, keterangan;
        Fitur(String kod, String kunci, String label, String keterangan) {
            this.kod = kod; this.kunci = kunci; this.label = label; this.keterangan = keterangan;
        }
        public String getKod() { return kod; }
        public String getKunci() { return kunci; }
        public String getLabel() { return label; }
        public String getKeterangan() { return keterangan; }
    }

    public record Status(Fitur fitur, boolean db, boolean dikunci, boolean aktif) {
        public Fitur getFitur() { return fitur; }
        public boolean isDb() { return db; }
        public boolean isDikunci() { return dikunci; }
        public boolean isAktif() { return aktif; }
    }

    private record Cache(boolean nilai, Instant tamat) {}

    private final JdbcTemplate jdbc;
    private final Map<Fitur, Cache> cache = new ConcurrentHashMap<>();
    private final long ttlMs;
    private final Set<String> paksaMati;

    public TetapanSistemService(JdbcTemplate jdbc,
                                @Value("${app.tetapan.cache-ttl-seconds:30}") long ttlSaat,
                                @Value("${app.fitur.paksa-mati:}") String paksaMati) {
        this.jdbc = jdbc;
        this.ttlMs = ttlSaat * 1000;
        this.paksaMati = Arrays.stream(paksaMati.split(",")).map(String::trim).map(String::toLowerCase)
                .filter(s -> !s.isEmpty()).collect(Collectors.toSet());
    }

    public boolean dikunci(Fitur f) { return paksaMati.contains(f.getKunci()); }

    public boolean dbNilai(Fitur f) {
        Instant now = Instant.now();
        Cache c = cache.get(f);
        if (c != null && now.isBefore(c.tamat())) return c.nilai();
        boolean v;
        try {
            Boolean r = jdbc.query("SELECT nilai = 'YA' FROM tetapan_sistem WHERE kod = ?",
                    rs -> rs.next() ? rs.getBoolean(1) : Boolean.FALSE, f.getKod());
            v = Boolean.TRUE.equals(r);
        } catch (Exception e) {
            log.warn("Gagal membaca tetapan {} (dianggap TIDAK): {}", f.getKod(), e.getMessage());
            return false;
        }
        cache.put(f, new Cache(v, now.plusMillis(ttlMs)));
        return v;
    }

    public boolean aktif(Fitur f) { return !dikunci(f) && dbNilai(f); }

    public List<Status> status() {
        return Arrays.stream(Fitur.values()).map(f -> new Status(f, dbNilai(f), dikunci(f), aktif(f))).toList();
    }

    public void tetapkan(Fitur f, boolean nilai, String oleh) {
        jdbc.update("UPDATE tetapan_sistem SET nilai = ?, id_kemaskini = ?, tarikh_kemaskini = now() WHERE kod = ?",
                nilai ? "YA" : "TIDAK", oleh, f.getKod());
        cache.remove(f);
    }
}
