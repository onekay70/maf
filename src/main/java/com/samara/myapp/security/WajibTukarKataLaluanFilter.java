package com.samara.myapp.security;

import com.samara.myapp.domain.Pengguna;
import com.samara.myapp.repo.PenggunaRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Halang pengguna yang masih menggunakan kata laluan lalai daripada membuka halaman lain.
 * Pengguna hanya dibenarkan melihat halaman tukar kata laluan, log keluar dan fail statik.
 *
 * <p>Hasil semakan disimpan dalam sesi (ikut nama pengguna) supaya pangkalan data tidak
 * ditanya pada setiap permintaan. Panggil {@link #lupakan(HttpSession)} selepas kata laluan
 * ditukar atau apabila pengguna bertukar akaun.
 */
public class WajibTukarKataLaluanFilter extends OncePerRequestFilter {
    public static final String LALUAN = "/wajib-tukar-kata-laluan";
    public static final String ATTR_SESI = "WAJIB_TUKAR_KATA_LALUAN";
    public static final String ATTR_NAMA = "WAJIB_TUKAR_KATA_LALUAN_NAMA";

    private static final List<String> DIBENARKAN = List.of(
            LALUAN, "/logout", "/error", "/css/", "/js/", "/webjars/", "/uploads/", "/favicon");

    private final PenggunaRepository penggunaRepo;

    public WajibTukarKataLaluanFilter(PenggunaRepository penggunaRepo) {
        this.penggunaRepo = penggunaRepo;
    }

    /** Buang cache sesi selepas kata laluan ditukar atau sesi bertukar pengguna. */
    public static void lupakan(HttpSession session) {
        if (session == null) return;
        session.removeAttribute(ATTR_SESI);
        session.removeAttribute(ATTR_NAMA);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            String path = req.getServletPath();
            boolean dibenar = DIBENARKAN.stream().anyMatch(path::startsWith);
            if (!dibenar && wajibTukar(req, auth.getName())) {
                res.sendRedirect(req.getContextPath() + LALUAN);
                return;
            }
        }
        chain.doFilter(req, res);
    }

    private boolean wajibTukar(HttpServletRequest req, String nama) {
        HttpSession session = req.getSession(false);
        if (session != null && nama.equals(session.getAttribute(ATTR_NAMA))
                && session.getAttribute(ATTR_SESI) instanceof Boolean cached) {
            return cached;
        }

        boolean wajib = penggunaRepo.findByNoPengenalan(nama)
                .map(Pengguna::isMestiTukarKataLaluan)
                .orElse(false);
        if (session != null) {
            session.setAttribute(ATTR_NAMA, nama);
            session.setAttribute(ATTR_SESI, wajib);
        }
        return wajib;
    }
}
