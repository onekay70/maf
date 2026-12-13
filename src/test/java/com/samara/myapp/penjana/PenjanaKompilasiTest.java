package com.samara.myapp.penjana;

import org.junit.jupiter.api.Test;

import javax.tools.JavaCompiler;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kompil kod yang dijana penjana. Ini menangkap templat yang rosak (misalnya menu turun
 * kunci asing) tanpa perlu menulis fail ke projek.
 */
class PenjanaKompilasiTest {

    @Test
    void kodYangDijanaTermasukKunciAsingBolehDikompil() throws Exception {
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        assertNotNull(javac, "JDK diperlukan untuk ujian kompilasi");

        Path tmp = Files.createTempDirectory("penjana-kompil");
        try {
            List<Path> sumber = new ArrayList<>();
            for (PenjanaService.GenFail g : new PenjanaService(null, null).jana(form())) {
                if (!g.path().endsWith(".java")) continue;
                Path p = tmp.resolve(g.path());
                Files.createDirectories(p.getParent());
                Files.writeString(p, g.content(), StandardCharsets.UTF_8);
                sumber.add(p);
            }
            assertTrue(sumber.size() >= 5, "fail Java tidak dijana");

            String cp = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
            Path keluar = Files.createDirectories(tmp.resolve("kelas"));
            try (StandardJavaFileManager fm = javac.getStandardFileManager(null, null, StandardCharsets.UTF_8)) {
                Iterable<? extends javax.tools.JavaFileObject> unit =
                        fm.getJavaFileObjectsFromPaths(sumber);
                List<String> pilihan = List.of("-classpath", cp, "-d", keluar.toString(), "--release", "21");
                boolean ok = javac.getTask(null, fm, null, pilihan, null, unit).call();
                assertEquals(true, ok, "kod yang dijana gagal dikompil");
            }
            assertTrue(Files.exists(keluar.resolve("com/samara/myapp/modul/produkuji/ProdukUjiService.class")));
        } finally {
            try (var walk = Files.walk(tmp)) {
                walk.sorted((a, b) -> b.getNameCount() - a.getNameCount()).forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (Exception ignored) { }
                });
            }
        }
    }

    private GenForm form() {
        GenForm f = new GenForm();
        f.setEntiti("ProdukUji");
        f.setLabel("Produk Uji");
        f.setJadual("produk_uji");
        f.setKodModul("PRODUK_UJI");
        f.setIkon("bi bi-box");
        f.setIndukKod("");
        f.setSusunan(99);
        f.setApi(true);
        f.setMenu(false);
        f.setJadualSedia(false);
        f.setVersi(99);

        LajurForm nama = new LajurForm();
        nama.setNama("nama");
        nama.setLabel("Nama");
        nama.setJenis("STRING");
        nama.setPanjang("100");
        nama.setWajib(true);
        nama.setCari(true);

        LajurForm kategori = new LajurForm();
        kategori.setNama("kategori_id");
        kategori.setLabel("Kategori");
        kategori.setJenis("LONG");
        kategori.setWajib(true);
        kategori.setRujukanJadual("kategori");
        kategori.setRujukanLajur("id");

        f.setLajur(List.of(nama, kategori));
        return f;
    }
}
