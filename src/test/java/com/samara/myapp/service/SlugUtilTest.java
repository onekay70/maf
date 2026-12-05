package com.samara.myapp.service;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SlugUtilTest {

    @Test
    void slugifyMembuangAksenDanSimbol() {
        assertEquals("selamat-datang-portal-baharu", SlugUtil.slugify("Selamat Datang, Portal Baharu!"));
        assertEquals("kafe-creme", SlugUtil.slugify("Kafé Crème"));
    }

    @Test
    void slugKosongMenjadiSifarPanjang() {
        assertEquals("", SlugUtil.slugify("   "));
    }

    @Test
    void unikMenambahNomborBilaSudahWujud() {
        Set<String> wujud = Set.of("tajuk", "tajuk-2");
        assertEquals("tajuk-3", SlugUtil.unik("tajuk", wujud::contains));
        assertEquals("post", SlugUtil.unik("", s -> false));
    }
}
