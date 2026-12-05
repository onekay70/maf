package com.example.myapp.audit;

import com.example.myapp.domain.Auditable;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PostRemove;
import jakarta.persistence.PostUpdate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Rekod CREATE / UPDATE / DELETE. Untuk UPDATE, butiran memaparkan "medan: lama -> baru".
 * Nilai lama diambil daripada gambar (snapshot) yang disimpan semasa @PostLoad.
 */
public class AuditTrailListener {
    private static final Logger log = LoggerFactory.getLogger(AuditTrailListener.class);
    private static final Set<String> RAHSIA = Set.of("kataLaluan", "password", "kodHash", "token");
    private static final Set<String> ABAIKAN = Set.of("idDaftar", "tarikhDaftar", "idKemaskini", "tarikhKemaskini", "auditSnapshot");
    private static final int MAKS_NILAI = 200;

    @PostLoad
    void selepasMuat(Object e) { simpan(e); }

    @PostPersist
    void selepasCipta(Object e) {
        tulis("CREATE", e, format(ambil(e), null));
        simpan(e);
    }

    @PostUpdate
    void selepasKemaskini(Object e) {
        Map<String, String> baru = ambil(e);
        Map<String, String> lama = e instanceof Auditable a ? a.auditSnapshot() : null;
        String butiran;
        if (lama == null) {
            butiran = "(nilai lama tidak diketahui)\n" + format(baru, null);
        } else {
            butiran = format(baru, lama);
            if (butiran.isBlank()) { simpan(e); return; }   // tiada perubahan medan perniagaan
        }
        tulis("UPDATE", e, butiran);
        simpan(e);
    }

    @PostRemove
    void selepasPadam(Object e) { tulis("DELETE", e, format(ambil(e), null)); }

    // ------------------------------------------------------------------
    private void simpan(Object e) {
        if (e instanceof Auditable a) a.auditSnapshot(ambil(e));
    }

    private void tulis(String tindakan, Object e, String butiran) {
        try {
            AuditTrailService svc = AppContextHolder.getBean(AuditTrailService.class);
            if (svc != null) svc.catat(tindakan, e.getClass().getSimpleName(), idOf(e), butiran);
        } catch (Exception ex) {
            log.warn("Gagal merekod jejak audit {} {}: {}", tindakan, e.getClass().getSimpleName(), ex.getMessage());
        }
    }

    /** lama == null: senaraikan semua nilai. Jika tidak: hanya medan yang berubah ("lama -> baru"). */
    private String format(Map<String, String> baru, Map<String, String> lama) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> en : baru.entrySet()) {
            String k = en.getKey();
            String nilaiBaru = en.getValue();
            if (lama == null) {
                append(sb, k + ": " + papar(k, nilaiBaru));
            } else {
                String nilaiLama = lama.get(k);
                if (!Objects.equals(nilaiLama, nilaiBaru)) {
                    append(sb, k + ": " + papar(k, nilaiLama) + " \u2192 " + papar(k, nilaiBaru));
                }
            }
        }
        return sb.toString();
    }

    private void append(StringBuilder sb, String s) {
        if (sb.length() > 0) sb.append('\n');
        sb.append(s);
    }

    private String papar(String medan, String nilai) {
        if (RAHSIA.contains(medan)) return "***";
        if (nilai == null) return "(kosong)";
        return nilai.length() > MAKS_NILAI ? nilai.substring(0, MAKS_NILAI) + "..." : nilai;
    }

    private Map<String, String> ambil(Object e) {
        Map<String, String> m = new LinkedHashMap<>();
        for (Class<?> c = e.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || Modifier.isTransient(f.getModifiers())
                        || ABAIKAN.contains(f.getName())) continue;
                try {
                    f.setAccessible(true);
                    Object v = f.get(e);
                    String s;
                    if (v == null) s = null;
                    else if (v instanceof Number || v instanceof CharSequence || v instanceof Boolean
                            || v instanceof java.time.temporal.Temporal) s = String.valueOf(v);
                    else if (getId(v) != null) s = "#" + getId(v);
                    else s = String.valueOf(v);
                    m.put(f.getName(), s);
                } catch (Exception ignored) {
                    // medan tidak boleh dibaca
                }
            }
        }
        return m;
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
}
