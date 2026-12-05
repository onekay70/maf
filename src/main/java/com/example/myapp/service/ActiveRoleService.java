package com.example.myapp.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/** Peranan AKTIF disimpan dalam sesi. Menu dan akses URL hanya mengikut peranan ini. */
@Service
public class ActiveRoleService {
    public static final String ATTR = "PERANAN_AKTIF";

    /** Semua peranan pengguna (tanpa awalan ROLE_). */
    public List<String> roles(Authentication a) {
        if (a == null) return List.of();
        return a.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(x -> x.startsWith("ROLE_"))
                .map(x -> x.substring(5))
                .toList();
    }

    /**
     * Peranan aktif. Jika sesi tiada pilihan: pengguna satu peranan -> peranan itu;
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

    /** @return true jika pengguna memang mempunyai peranan itu dan ia ditetapkan sebagai aktif */
    public boolean tetapkan(HttpSession session, Authentication a, String kod) {
        if (session == null || kod == null || !roles(a).contains(kod)) return false;
        session.setAttribute(ATTR, kod);
        return true;
    }
}
