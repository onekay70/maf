package com.example.myapp.domain.kod;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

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

    public static KodJenis fromSlug(String slug) {
        for (KodJenis j : values()) {
            if (j.slug.equals(slug)) return j;
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Jenis kod tidak dikenali: " + slug);
    }
}
