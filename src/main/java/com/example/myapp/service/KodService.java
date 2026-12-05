package com.example.myapp.service;

import com.example.myapp.domain.kod.KodBase;
import com.example.myapp.domain.kod.KodBerinduk;
import com.example.myapp.domain.kod.KodJenis;
import com.example.myapp.web.KodForm;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Transactional
public class KodService {

    @PersistenceContext
    private EntityManager em;

    private String entityName(KodJenis j) {
        return em.getMetamodel().entity(j.getType()).getName();
    }

    @Transactional(readOnly = true)
    public Page<KodBase> search(KodJenis j, String q, Pageable p) {
        String name = entityName(j);
        boolean filter = q != null && !q.isBlank();
        String where = filter ? " where lower(e.kod) like :q or lower(e.keterangan) like :q" : "";
        TypedQuery<KodBase> data = em.createQuery(
                "select e from " + name + " e" + where + " order by e.turutan, e.id", KodBase.class);
        TypedQuery<Long> count = em.createQuery("select count(e) from " + name + " e" + where, Long.class);
        if (filter) {
            String like = "%" + q.toLowerCase() + "%";
            data.setParameter("q", like);
            count.setParameter("q", like);
        }
        data.setFirstResult((int) p.getOffset());
        data.setMaxResults(p.getPageSize());
        return new PageImpl<>(data.getResultList(), p, count.getSingleResult());
    }

    @Transactional(readOnly = true)
    public KodBase get(KodJenis j, Long id) {
        KodBase e = em.find(j.getType(), id);
        if (e == null) throw new IllegalArgumentException("Rekod tidak wujud: " + id);
        return e;
    }

    @Transactional(readOnly = true)
    public boolean kodTaken(KodJenis j, String kod, Long exceptId) {
        String name = entityName(j);
        String jpql = "select count(e) from " + name + " e where lower(e.kod) = :k"
                + (exceptId != null ? " and e.id <> :id" : "");
        TypedQuery<Long> q = em.createQuery(jpql, Long.class).setParameter("k", kod.toLowerCase());
        if (exceptId != null) q.setParameter("id", exceptId);
        return q.getSingleResult() > 0;
    }

    // ---------------- hierarki ----------------

    /** Pilihan (aktif sahaja) untuk dropdown. Jenis akar: semua. Jenis berinduk: yang bawah indukId (kosong jika null). */
    @Transactional(readOnly = true)
    public List<KodBase> pilihan(KodJenis j, Long indukId) {
        String name = entityName(j);
        if (j.getInduk() == null) {
            return em.createQuery("select e from " + name + " e where e.flagAktif = true order by e.turutan, e.id",
                    KodBase.class).getResultList();
        }
        if (indukId == null) return List.of();
        return em.createQuery("select e from " + name + " e where e.flagAktif = true and e.idInduk = :i order by e.turutan, e.id",
                KodBase.class).setParameter("i", indukId).getResultList();
    }

    /** Id leluhur dari akar hingga induk terus. Contoh Mukim: [idNegeri, idDaerah]. */
    @Transactional(readOnly = true)
    public List<Long> rantaiId(KodJenis j, Long idInduk) {
        LinkedList<Long> out = new LinkedList<>();
        KodJenis p = j.getInduk();
        Long cur = idInduk;
        while (p != null && cur != null) {
            KodBase e = em.find(p.getType(), cur);
            if (e == null) break;
            out.addFirst(cur);
            cur = e instanceof KodBerinduk b ? b.getIdInduk() : null;
            p = p.getInduk();
        }
        return out;
    }

    @Transactional(readOnly = true)
    public boolean indukWujud(KodJenis j, Long idInduk) {
        KodJenis p = j.getInduk();
        return p != null && idInduk != null && em.find(p.getType(), idInduk) != null;
    }

    /** Peta id induk -> "kod - keterangan" untuk paparan senarai. */
    @Transactional(readOnly = true)
    public Map<Long, String> labelInduk(KodJenis j, Collection<Long> ids) {
        KodJenis p = j.getInduk();
        Set<Long> unik = new HashSet<>();
        for (Long id : ids) if (id != null) unik.add(id);
        if (p == null || unik.isEmpty()) return Map.of();
        Map<Long, String> out = new HashMap<>();
        em.createQuery("select e from " + entityName(p) + " e where e.id in :ids", KodBase.class)
                .setParameter("ids", unik).getResultList()
                .forEach(e -> out.put(e.getId(), e.getKod() + " - " + e.getKeterangan()));
        return out;
    }

    // ---------------- tulis ----------------

    public KodBase save(KodJenis j, KodForm f) {
        KodBase e;
        boolean isNew = f.getId() == null;
        if (isNew) {
            try {
                e = j.getType().getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException(ex);
            }
        } else {
            e = get(j, f.getId());
        }
        e.setKod(f.getKod());
        e.setKeterangan(f.getKeterangan());
        e.setTurutan(f.getTurutan());
        e.setFlagAktif(f.isFlagAktif());
        if (e instanceof KodBerinduk b) b.setIdInduk(f.getIdInduk());
        if (isNew) em.persist(e);
        return e;
    }

    public void delete(KodJenis j, Long id) {
        em.remove(get(j, id));
        em.flush();
    }
}
