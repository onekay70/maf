package com.example.myapp.domain.kod;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedList;
import java.util.List;

public enum KodJenis {
    AGAMA("agama", "Agama", Agama.class),
    BANDAR("bandar", "Bandar", Bandar.class),
    BANGSA("bangsa", "Bangsa", Bangsa.class),
    BANK("bank", "Bank", Bank.class),
    DAERAH("daerah", "Daerah", Daerah.class),
    ETNIK("etnik", "Etnik", Etnik.class),
    GELARAN("gelaran", "Gelaran", Gelaran.class),
    MUKIM("mukim", "Mukim", Mukim.class),
    NEGARA("negara", "Negara", Negara.class),
    NEGERI("negeri", "Negeri", Negeri.class),
    POSKOD("poskod", "Poskod", Poskod.class),
    STATUS("status", "Status", Status.class),
    WARGANEGARA("warganegara", "Warganegara", Warganegara.class),
    ZON("zon", "Zon", Zon.class);

    private final String slug;
    private final String label;
    private final Class<? extends KodBase> type;

    KodJenis(String slug, String label, Class<? extends KodBase> type) {
        this.slug = slug;
        this.label = label;
        this.type = type;
    }

    public String getSlug() { return slug; }
    public String getLabel() { return label; }
    public Class<? extends KodBase> getType() { return type; }

    /** Jenis induk (null jika tiada hierarki). Negeri > Daerah > Mukim, Poskod > Bandar. */
    public KodJenis getInduk() {
        return switch (this) {
            case DAERAH -> NEGERI;
            case MUKIM -> DAERAH;
            case BANDAR -> POSKOD;
            default -> null;
        };
    }

    /** Senarai leluhur, bermula dari akar. Contoh MUKIM -> [NEGERI, DAERAH]. */
    public List<KodJenis> getRantai() {
        LinkedList<KodJenis> l = new LinkedList<>();
        for (KodJenis p = getInduk(); p != null; p = p.getInduk()) l.addFirst(p);
        return l;
    }

    public static KodJenis fromSlug(String slug) {
        for (KodJenis j : values()) {
            if (j.slug.equals(slug)) return j;
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Jenis kod tidak dikenali: " + slug);
    }
}
