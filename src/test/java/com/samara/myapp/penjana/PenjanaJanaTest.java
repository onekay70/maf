package com.samara.myapp.penjana;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Semak fail yang dijana penjana tanpa pangkalan data. */
class PenjanaJanaTest {

    private GenForm form(boolean jadualSedia, boolean menu) {
        GenForm f = new GenForm();
        f.setEntiti("ProdukUji");
        f.setLabel("Produk Uji");
        f.setJadual("produk_uji");
        f.setKodModul("PRODUK_UJI");
        f.setIkon("bi bi-box");
        f.setIndukKod("");
        f.setSusunan(99);
        f.setApi(true);
        f.setMenu(menu);
        f.setJadualSedia(jadualSedia);
        f.setVersi(99);

        LajurForm nama = new LajurForm();
        nama.setNama("nama");
        nama.setLabel("Nama");
        nama.setJenis("STRING");
        nama.setPanjang("100");
        nama.setWajib(true);
        nama.setPapar(true);
        nama.setCari(true);

        LajurForm harga = new LajurForm();
        harga.setNama("harga");
        harga.setLabel("Harga");
        harga.setJenis("DECIMAL");
        harga.setPanjang("12,2");
        harga.setPapar(true);

        f.setLajur(List.of(nama, harga));
        return f;
    }

    private String cari(List<PenjanaService.GenFail> fail, String akhiran) {
        return fail.stream().filter(g -> g.path().endsWith(akhiran)).map(PenjanaService.GenFail::content)
                .findFirst().orElse("");
    }

    @Test
    void janaFailAsasDanUjianAsap() {
        List<PenjanaService.GenFail> fail = new PenjanaService(null, null).jana(form(false, true));

        String controller = cari(fail, "ProdukUjiController.java");
        assertTrue(controller.contains("class ProdukUjiController"), "controller tidak dijana");
        assertTrue(controller.contains("\"/admin/produk-uji\""), "laluan controller salah");

        String ujian = cari(fail, "ProdukUjiControllerTest.java");
        assertTrue(ujian.contains("class ProdukUjiControllerTest"), "ujian asap tidak dijana");
        assertTrue(ujian.contains("get(\"/admin/produk-uji\")"), "laluan senarai dalam ujian salah");
        assertTrue(ujian.contains("get(\"/admin/produk-uji/new\")"), "laluan borang dalam ujian salah");
        assertTrue(ujian.contains("view().name(\"modul/produkuji/list\")"), "nama view senarai salah");

        String migrasi = cari(fail, "V99__modul_produkuji.sql");
        assertTrue(migrasi.contains("CREATE TABLE produk_uji"), "migrasi tidak mencipta jadual");
        assertTrue(migrasi.contains("INSERT INTO modul"), "menu tidak dijana");
    }

    @Test
    void jadualSediaAdaTidakMenciptaJadual() {
        List<PenjanaService.GenFail> fail = new PenjanaService(null, null).jana(form(true, true));

        String migrasi = cari(fail, "V99__modul_produkuji.sql");
        assertTrue(migrasi.contains("sudah wujud"), "nota jadual sedia ada tiada");
        assertFalse(migrasi.contains("CREATE TABLE"), "CREATE TABLE tidak sepatutnya dijana");
        assertTrue(migrasi.contains("INSERT INTO modul"), "menu masih perlu dijana");
    }

    @Test
    void lajurKunciAsingMenjanaMenuTurunDanPilihan() {
        GenForm f = form(false, true);
        LajurForm kategori = new LajurForm();
        kategori.setNama("kategori_id");
        kategori.setLabel("Kategori");
        kategori.setJenis("LONG");
        kategori.setWajib(true);
        kategori.setPapar(true);
        kategori.setRujukanJadual("kategori");
        kategori.setRujukanLajur("id");
        f.setLajur(List.of(f.getLajur().get(0), kategori));

        List<PenjanaService.GenFail> fail = new PenjanaService(null, null).jana(f);

        String borang = cari(fail, "form.html");
        assertTrue(borang.contains("<select th:field=\"*{kategoriId}\""), "menu turun tidak dijana: " + borang);
        assertTrue(borang.contains("${pilihanKategoriId}"), "senarai pilihan tidak dijana");
        assertTrue(borang.contains("th:value=\"${o.id}\""), "nilai pilihan salah");

        String servis = cari(fail, "ProdukUjiService.java");
        assertTrue(servis.contains("pilihanKategoriId()"), "kaedah pilihan tiada dalam servis");
        assertTrue(servis.contains("from kategori"), "SQL pilihan tidak merujuk jadual kategori");

        String controller = cari(fail, "ProdukUjiController.java");
        assertTrue(controller.contains("model.addAttribute") || controller.contains("m.addAttribute"), "atribut model tiada");
        assertTrue(controller.contains("\"pilihanKategoriId\""), "nama atribut model salah");
    }

    @Test
    void jadualSediaAdaTanpaMenuTiadaMigrasi() {
        List<PenjanaService.GenFail> fail = new PenjanaService(null, null).jana(form(true, false));

        assertTrue(fail.stream().noneMatch(g -> g.path().endsWith(".sql")),
                "tiada migrasi sepatutnya dijana");
        assertTrue(fail.stream().anyMatch(g -> g.path().endsWith("ProdukUjiControllerTest.java")),
                "ujian asap masih perlu dijana");
    }
}
