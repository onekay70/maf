package com.example.myapp.service;

import com.example.myapp.domain.kod.KodBase;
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
        if (isNew) em.persist(e);
        return e;
    }

    public void delete(KodJenis j, Long id) {
        em.remove(get(j, id));
        em.flush();
    }
}
