-- V5: menu Dokumentasi API kini membuka halaman dalam layout AdminLTE
UPDATE modul SET url = '/admin/api-docs', keterangan = 'Dokumentasi API (Swagger)' WHERE kod = 'API_DOCS';
