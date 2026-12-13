package com.samara.myapp.penjana;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ujian unit parser DDL penjana. Tiada pangkalan data diperlukan. */
class DdlParserTest {

    @Test
    void membacaJadualDanLajurAsas() {
        DdlParser.Hasil h = DdlParser.parse("""
                CREATE TABLE produk (
                    id BIGSERIAL PRIMARY KEY,
                    nama VARCHAR(100) NOT NULL UNIQUE,
                    harga NUMERIC(12,2),
                    aktif BOOLEAN NOT NULL DEFAULT TRUE
                );
                """);

        assertEquals("produk", h.jadual());
        assertTrue(h.ralat().isEmpty(), String.join("; ", h.ralat()));
        assertEquals(3, h.lajur().size(), "id dan audit tidak sepatutnya masuk borang");

        LajurForm nama = cari(h, "nama");
        assertNotNull(nama);
        assertEquals("STRING", nama.getJenis());
        assertEquals("100", nama.getPanjang());
        assertTrue(nama.isWajib());
        assertTrue(nama.isUnik());
        assertEquals("Nama", nama.getLabel());

        LajurForm harga = cari(h, "harga");
        assertEquals("DECIMAL", harga.getJenis());
        assertEquals("12,2", harga.getPanjang());

        LajurForm aktif = cari(h, "aktif");
        assertEquals("BOOLEAN", aktif.getJenis());
        assertFalse(aktif.isWajib(), "BOOLEAN tidak pernah wajib dalam borang");
    }

    @Test
    void membacaKunciAsingDalamLajur() {
        DdlParser.Hasil h = DdlParser.parse("""
                CREATE TABLE produk (
                    nama VARCHAR(100),
                    kategori_id BIGINT NOT NULL REFERENCES kategori(id)
                );
                """);

        assertTrue(h.ralat().isEmpty(), String.join("; ", h.ralat()));
        LajurForm kategori = cari(h, "kategori_id");
        assertNotNull(kategori);
        assertEquals("LONG", kategori.getJenis());
        assertEquals("kategori", kategori.getRujukanJadual());
        assertEquals("id", kategori.getRujukanLajur());
    }

    @Test
    void membacaKunciAsingPeringkatJadual() {
        DdlParser.Hasil h = DdlParser.parse("""
                CREATE TABLE produk (
                    nama VARCHAR(100),
                    kategori_id BIGINT,
                    CONSTRAINT fk_produk_kategori FOREIGN KEY (kategori_id) REFERENCES kategori (id)
                );
                """);

        assertTrue(h.ralat().isEmpty(), String.join("; ", h.ralat()));
        LajurForm kategori = cari(h, "kategori_id");
        assertNotNull(kategori);
        assertEquals("kategori", kategori.getRujukanJadual());
        assertEquals("id", kategori.getRujukanLajur());
        assertTrue(h.amaran().stream().anyMatch(a -> a.contains("Kunci asing")),
                "amaran kunci asing sepatutnya dicatat: " + h.amaran());
    }

    @Test
    void kunciAsingTanpaLajurTidakMeletupkanParser() {
        DdlParser.Hasil h = DdlParser.parse("""
                CREATE TABLE produk (
                    nama VARCHAR(100),
                    CONSTRAINT fk_pelik FOREIGN KEY (nama) REFERENCES kategori
                );
                """);

        LajurForm nama = cari(h, "nama");
        assertNotNull(nama);
        assertNull(nama.getRujukanJadual());
        assertTrue(h.ralat().isEmpty(), String.join("; ", h.ralat()));
    }

    @Test
    void menolakDdlKosongAtauTanpaCreateTable() {
        assertFalse(DdlParser.parse("").ralat().isEmpty());
        assertFalse(DdlParser.parse("SELECT 1").ralat().isEmpty());
    }

    @Test
    void melaporkanJenisTidakDisokong() {
        DdlParser.Hasil h = DdlParser.parse("CREATE TABLE u (data jsonb);");
        assertTrue(h.ralat().stream().anyMatch(r -> r.contains("jsonb")), h.ralat().toString());
    }

    @Test
    void membuangKomenDanMengendalikanKomaDalamKurungan() {
        DdlParser.Hasil h = DdlParser.parse("""
                -- komen
                CREATE TABLE u (
                    harga NUMERIC(12,2), /* komen */
                    nama VARCHAR(50)
                );
                """);
        assertTrue(h.ralat().isEmpty(), String.join("; ", h.ralat()));
        assertEquals(2, h.lajur().size());
    }

    private static LajurForm cari(DdlParser.Hasil h, String nama) {
        return h.lajur().stream().filter(l -> nama.equals(l.getNama())).findFirst().orElse(null);
    }
}
