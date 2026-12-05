package com.example.myapp.service;

import com.example.myapp.repo.PenggunaPerananRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.List;
import java.util.Optional;

/**
 * Peranan AKTIF disimpan dalam sesi. Menu dan akses URL hanya mengikut peranan ini.
 * Senarai peranan dibaca daripada DATABASE (bukan authorities sesi), jadi perubahan peranan
 * atau penyahaktifan akaun berkuat kuasa serta-merta tanpa log masuk semula.
 */
@Service
public class ActiveRoleService {
    public static final String ATTR = "PERANAN_AKTIF";
    private static final String CACHE_PREFIX = "ROLES_CACHE:";

    private final PenggunaPerananRepository ppRepo;

    public ActiveRoleService(PenggunaPerananRepository ppRepo) { this.ppRepo = ppRepo; }

    /** Semua peranan semasa pengguna (satu query setiap permintaan). */
    @SuppressWarnings("unchecked")
    public List<String> roles(Authentication a) {
        if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) return List.of();
        String no = a.getName();
        RequestAttributes ra = RequestContextHolder.getRequestAttributes();
        String kunci = CACHE_PREFIX + no;
        if (ra != null) {
            Object cache = ra.getAttribute(kunci, RequestAttributes.SCOPE_REQUEST);
            if (cache instanceof List<?> l) return (List<String>) l;
        }
        List<String> hasil = List.copyOf(ppRepo.kodPerananAktif(no));
        if (ra != null) ra.setAttribute(kunci, hasil, RequestAttributes.SCOPE_REQUEST);
        return hasil;
    }

    /**
     * Peranan aktif. Jika sesi tiada pilihan yang sah: pengguna satu peranan -> peranan itu;
     * pengguna berbilang peranan -> kosong (mesti memilih di /pilih-peranan).
     */
    public Optional<String> aktif(HttpSession session, Authentication a) {
        List<String> r = roles(a);
        if (r.isEmpty()) return Optional.empty();
        if (session != null && session.getAttribute(ATTR) instanceof String s && r.contains(s)) {
            return Optional.of(s);
        }
        if (r.size() == 1) {
            if (session != null) session.setAttribute(ATTR, r.get(0));
            return Optional.of(r.get(0));
        }
        return Optional.empty();
    }

    /** @return true jika pengguna memang mempunyai peranan itu (mengikut database) dan ia ditetapkan sebagai aktif */
    public boolean tetapkan(HttpSession session, Authentication a, String kod) {
        if (session == null || kod == null || !roles(a).contains(kod)) return false;
        session.setAttribute(ATTR, kod);
        return true;
    }
}
