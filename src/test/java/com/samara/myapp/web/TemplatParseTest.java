package com.samara.myapp.web;

import org.junit.jupiter.api.Test;
import org.thymeleaf.IEngineConfiguration;
import org.thymeleaf.context.EngineContext;
import org.thymeleaf.engine.TemplateData;
import org.thymeleaf.engine.TemplateManager;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/** Penguraian sahaja (tanpa penilaian) untuk mengesan ralat sintaks Thymeleaf. */
class TemplatParseTest {

    @Test
    void templatYangDiubahBolehDiurai() {
        SpringTemplateEngine engine = new SpringTemplateEngine();
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        engine.setTemplateResolver(resolver);

        IEngineConfiguration conf = engine.getConfiguration();
        TemplateManager manager = (TemplateManager) conf.getTemplateManager();

        List<String> templat = List.of(
                "layout/main", "fragments/sidebar", "fragments/common", "fragments/page",
                "profil/index", "profil/kandungan", "profil/modal", "kawalan-akaun/index", "emel/tukar-emel", "login",
                "pengguna/list", "pengguna/form", "peranan/list", "peranan/form",
                "peranan-pengguna/list", "peranan-pengguna/form", "modul/list", "modul/form",
                "capaian-modul/list", "capaian-modul/form", "kod/list", "kod/form",
                "katalog/list", "katalog/form", "post/list", "post/form",
                "jejak-audit/list", "log-emel/list", "komunikasi/templat-list", "komunikasi/templat-form",
                "komunikasi/hantar", "sokongan/index", "tetapan/index", "penjana/index", "admin/api-docs",
                "dashboard", "dokumentasi/index", "carian/index", "layout/public", "public/home",
                "error/ralat");
        for (String t : templat) {
            String nama = t + ".html";
            TemplateData data = new TemplateData(nama, null, null, TemplateMode.HTML, null);
            EngineContext ctx = new EngineContext(conf, data, null, Locale.getDefault(), null);
            assertDoesNotThrow(
                    () -> manager.parseStandalone(ctx, nama, null, TemplateMode.HTML, false, true),
                    "Templat gagal diurai: " + t);
        }
    }
}
