package com.samara.myapp.security;

import com.samara.myapp.domain.Pengguna;
import com.samara.myapp.repo.PenggunaRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Halang pengguna yang masih menggunakan kata laluan lalai daripada membuka halaman lain.
 * Pengguna hanya dibenarkan melihat halaman tukar kata laluan, log keluar dan fail statik.
 */
public class WajibTukarKataLaluanFilter extends OncePerRequestFilter {
    public static final String LALUAN = "/wajib-tukar-kata-laluan";

    private static final List<String> DIBENARKAN = List.of(
            LALUAN, "/logout", "/error", "/css/", "/js/", "/webjars/", "/uploads/", "/favicon");

    private final PenggunaRepository penggunaRepo;

    public WajibTukarKataLaluanFilter(PenggunaRepository penggunaRepo) {
        this.penggunaRepo = penggunaRepo;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            String path = req.getServletPath();
            boolean dibenar = DIBENARKAN.stream().anyMatch(path::startsWith);
            if (!dibenar && wajibTukar(auth.getName())) {
                res.sendRedirect(req.getContextPath() + LALUAN);
                return;
            }
        }
        chain.doFilter(req, res);
    }

    private boolean wajibTukar(String nama) {
        return penggunaRepo.findByNoPengenalan(nama)
                .map(Pengguna::isMestiTukarKataLaluan)
                .orElse(false);
    }
}
