package com.example.myapp.domain.kod;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedList;
import java.util.List;

/**
 * Senarai jenis kod. Parameter ke-4 ialah slug jenis INDUK (null = tiada induk).
 * Contoh hierarki: Negeri > Daerah > Mukim, Poskod > Bandar. Tukar di sini untuk mengubah hubungan
 * (kemudian tambah lajur id_induk melalui migrasi dan medan induk pada entiti berkaitan).
 */
public enum KodJenis {
    AGAMA("agama", "Agama", Agama.class, null),
    BANDAR("bandar", "Bandar", Bandar.class, "poskod"),
    BANGSA("bangsa", "Bangsa", Bangsa.class, null),
    BANK("bank", "Bank", Bank.class, null),
    DAERAH("daerah", "Daerah", Daerah.class, "negeri"),
    ETNIK("etnik", "Etnik", Etnik.class, null),
    GELARAN("gelaran", "Gelaran", Gelaran.class, null),
    MUKIM("mukim", "Mukim", Mukim.class, "daerah"),
    NEGARA("negara", "Negara", Negara.class, null),
    NEGERI("negeri", "Negeri", Negeri.class, null),
    POSKOD("poskod", "Poskod", Poskod.class, null),
    STATUS("status", "Status", Status.class, null),
    WARGANEGARA("warganegara", "Warganegara", Warganegara.class, null),
    ZON("zon", "Zon", Zon.class, null);

    private final String slug;
    private final String label;
    private final Class<? extends KodBase> type;
    private final String indukSlug;

    KodJenis(String slug, String label, Class<? extends KodBase> type, String indukSlug) {
        this.slug = slug;
        this.label = label;
        this.type = type;
        this.indukSlug = indukSlug;
    }

    public String getSlug() { return slug; }
    public String getLabel() { return label; }
    public Class<? extends KodBase> getType() { return type; }
    public boolean isBerinduk() { return indukSlug != null; }
    public KodJenis getIndukJenis() { return indukSlug == null ? null : fromSlug(indukSlug); }

    /** Semua induk, dari peringkat teratas ke bawah. Contoh Mukim: [Negeri, Daerah]. */
    public List<KodJenis> getRantai() {
        LinkedList<KodJenis> l = new LinkedList<>();
        for (KodJenis c = getIndukJenis(); c != null; c = c.getIndukJenis()) l.addFirst(c);
        return l;
    }

    public static KodJenis fromSlug(String slug) {
        for (KodJenis j : values()) {
            if (j.slug.equals(slug)) return j;
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Jenis kod tidak dikenali: " + slug);
    }
}
