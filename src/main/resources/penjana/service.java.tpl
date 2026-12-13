package com.samara.myapp.modul.@@PKG@@;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@Transactional
public class @@ENTITY@@Service {
    private final @@ENTITY@@Repository repo;
    private final JdbcTemplate jdbc;

    public @@ENTITY@@Service(@@ENTITY@@Repository repo, JdbcTemplate jdbc) {
        this.repo = repo;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public Page<@@ENTITY@@> cari(String q, Pageable p) {
@@SERVICE_CARI_BODY@@
    }

    @Transactional(readOnly = true)
    public @@ENTITY@@ get(Long id) {
        return repo.findById(id).orElseThrow(() -> new IllegalArgumentException("@@LABEL@@ tidak wujud: " + id));
    }
@@SERVICE_UNIK_METHODS@@@@SERVICE_PILIHAN@@
    public @@ENTITY@@ simpan(@@ENTITY@@Form f) {
        @@ENTITY@@ e = f.getId() == null ? new @@ENTITY@@() : get(f.getId());
@@SERVICE_ASSIGN@@
        return repo.save(e);
    }

    @Transactional(readOnly = true)
    public @@ENTITY@@Form kepadaForm(@@ENTITY@@ e) {
        @@ENTITY@@Form f = new @@ENTITY@@Form();
        f.setId(e.getId());
@@SERVICE_TOFORM@@
        return f;
    }

    public void padam(Long id) {
        repo.delete(get(id));
        repo.flush();
    }

    private static String t(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
