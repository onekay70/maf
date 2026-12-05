package com.example.myapp.service;

import java.text.Normalizer;
import java.util.function.Predicate;

public final class SlugUtil {
    private SlugUtil() {}

    public static String slugify(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        n = n.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
        return n.length() > 150 ? n.substring(0, 150).replaceAll("-+$", "") : n;
    }

    /** Pulangkan slug unik: tambah -2, -3 ... jika sudah wujud. */
    public static String unik(String asas, Predicate<String> wujud) {
        String base = asas == null || asas.isBlank() ? "post" : asas;
        String s = base;
        int i = 2;
        while (wujud.test(s)) s = base + "-" + i++;
        return s;
    }
}
