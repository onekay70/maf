package com.samara.myapp;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ujian integrasi dengan PostgreSQL sebenar.
 *
 * <p>Konteks Spring hanya boleh bermula jika:
 * <ul>
 *   <li>semua migrasi Flyway berjaya dijalankan, dan</li>
 *   <li>Hibernate {@code ddl-auto=validate} mendapati skema sepadan dengan entiti.</li>
 * </ul>
 *
 * <p>Ujian ini dilangkau jika {@code IT_DB_URL} tidak ditetapkan, supaya
 * {@code mvn verify} tanpa pangkalan data masih lulus. CI menetapkan pemboleh ubah itu.
 * Jalankan secara tempatan:
 * <pre>
 * docker compose up -d postgres
 * IT_DB_URL='jdbc:postgresql://localhost:5432/myapp' IT_DB_USER=myapp IT_DB_PASSWORD=myapp mvn -B verify
 * </pre>
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.datasource.url=${IT_DB_URL}",
                "spring.datasource.username=${IT_DB_USER:myapp}",
                "spring.datasource.password=${IT_DB_PASSWORD:myapp}",
                "app.jwt.secret=${IT_JWT_SECRET:rahsia-ujian-integrasi-yang-cukup-panjang-untuk-hs256}",
                "app.mail.enabled=false",
                "app.captcha.enabled=false",
                "app.pembersihan.enabled=false"
        })
@EnabledIfEnvironmentVariable(named = "IT_DB_URL", matches = ".+")
class PangkalanDataIntegrasiTest {

    @Autowired Flyway flyway;
    @Autowired JdbcTemplate jdbc;

    @Value("${spring.jpa.hibernate.ddl-auto}")
    String ddlAuto;

    @Test
    void semuaMigrasiDijalankanDanSkemaSepadanDenganEntiti() {
        assertEquals("validate", ddlAuto, "ujian ini mesti berjalan dengan ddl-auto=validate");

        MigrationInfo[] semua = flyway.info().all();
        assertTrue(semua.length > 0, "tiada migrasi Flyway dijumpai");

        for (MigrationInfo m : semua) {
            assertEquals(MigrationState.SUCCESS, m.getState(),
                    "Migrasi " + m.getVersion() + " (" + m.getScript() + ") tidak berjaya: " + m.getState());
        }

        assertEquals(0, flyway.info().pending().length, "masih ada migrasi yang belum dijalankan");
        assertNotNull(flyway.info().current(), "tiada versi migrasi semasa");
    }

    @Test
    void dataAsasDaripadaMigrasiWujud() {
        assertTrue(kira("pengguna") > 0, "jadual pengguna kosong selepas migrasi");
        assertTrue(kira("peranan") > 0, "jadual peranan kosong selepas migrasi");
        assertTrue(kira("modul") > 0, "jadual modul kosong selepas migrasi");

        Integer pentadbir = jdbc.queryForObject(
                "select count(*) from pengguna where no_pengenalan = 'admin'", Integer.class);
        assertEquals(1, pentadbir, "akaun admin daripada migrasi tidak dijumpai");
    }

    private int kira(String jadual) {
        Integer n = jdbc.queryForObject("select count(*) from " + jadual, Integer.class);
        return n == null ? 0 : n;
    }
}
