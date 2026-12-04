package com.example.myapp.audit;

import jakarta.persistence.PostPersist;
import jakarta.persistence.PostRemove;
import jakarta.persistence.PostUpdate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Set;

/** JPA entity listener: rekod CREATE / UPDATE / DELETE untuk semua entiti yang extends Auditable. */
public class AuditTrailListener {
    private static final Logger log = LoggerFactory.getLogger(AuditTrailListener.class);
    private static final Set<String> RAHSIA = Set.of("kataLaluan", "password", "kodHash", "token");
    private static final Set<String> ABAIKAN = Set.of("idDaftar", "tarikhDaftar", "idKemaskini", "tarikhKemaskini");

    @PostPersist
    void selepasCipta(Object e) { tulis("CREATE", e); }

    @PostUpdate
    void selepasKemaskini(Object e) { tulis("UPDATE", e); }

    @PostRemove
    void selepasPadam(Object e) { tulis("DELETE", e); }

    private void tulis(String tindakan, Object e) {
        try {
            AuditTrailService svc = AppContextHolder.getBean(AuditTrailService.class);
            if (svc != null) {
                svc.catat(tindakan, e.getClass().getSimpleName(), idOf(e), snapshot(e));
            }
        } catch (Exception ex) {
            log.warn("Gagal merekod jejak audit {} {}: {}", tindakan, e.getClass().getSimpleName(), ex.getMessage());
        }
    }

    private String idOf(Object e) {
        Object id = getId(e);
        return id == null ? null : String.valueOf(id);
    }

    private Object getId(Object o) {
        try {
            Method m = o.getClass().getMethod("getId");
            return m.invoke(o);
        } catch (Exception ex) {
            return null;
        }
    }

    /** Ringkasan medan (nilai terkini). Medan sulit dilangkau; relasi dipaparkan sebagai id. */
    private String snapshot(Object e) {
        StringBuilder sb = new StringBuilder();
        for (Class<?> c = e.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || ABAIKAN.contains(f.getName())) continue;
                try {
                    f.setAccessible(true);
                    Object v = f.get(e);
                    String s;
                    if (RAHSIA.contains(f.getName())) s = "***";
                    else if (v != null && getId(v) != null && !(v instanceof Number) && !(v instanceof CharSequence)) s = "#" + getId(v);
                    else s = String.valueOf(v);
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(f.getName()).append('=').append(s);
                } catch (Exception ignored) {
                    // medan tidak boleh dibaca: abaikan
                }
            }
        }
        return sb.toString();
    }
}
