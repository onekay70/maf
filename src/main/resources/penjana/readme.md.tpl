# Modul @@LABEL@@ (@@ENTITY@@) — dijana oleh Penjana CRUD

Fail dijana:
- Java: `src/main/java/com/samara/myapp/modul/@@PKG@@/` (Entity, Repository, Service, Form, Controller@@API_NOTE@@)
- Templat: `src/main/resources/templates/modul/@@PKG@@/` (list.html, form.html)
- Ujian asap: `src/test/java/com/samara/myapp/modul/@@PKG@@/@@ENTITY@@ControllerTest.java`
- Migrasi: `src/main/resources/db/migration/@@MIGRASI@@` — @@MIGRASI_NOTE@@

Langkah seterusnya:
1. Semak dan sesuaikan kod (ini hanya titik permulaan).
2. Mulakan semula aplikasi supaya Flyway menjalankan migrasi dan kelas baharu dimuatkan.
3. URL: `/admin/@@SLUG@@`. Jika menu dicipta, peranan ADMIN sudah diberi capaian; beri capaian kepada peranan lain melalui menu Capaian Modul.
4. Jangan edit migrasi selepas ia dijalankan; tambah `V{n}__...sql` baharu untuk perubahan jadual.
5. Hubungan antara jadual (FK / @ManyToOne) tidak dijana; tambah secara manual.
6. Jalankan `mvn -B test` selepas semakan. Ujian asap hanya menyemak laluan dan nama view.
