package com.samara.myapp.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Buat sesi awal HANYA untuk laluan GET awam yang borangnya perlukan token CSRF.
 *
 * Masalah: halaman login menulis kepala besar (CSS kaca) sebelum Thymeleaf
 * menambah token CSRF. Jika respons sudah dikomit, sesi tidak boleh dibuat lagi.
 * Senarai ini dikecilkan kepada borang awam yang benar-benar perlukan sesi,
 * supaya sesi tidak dicipta untuk setiap permintaan lain (statik, API, dll).
 *
 * Laluan lain (termasuk semua POST) tidak disentuh di sini: tukar kata laluan,
 * peranan aktif dan sebagainya sudah ada sesi sedia ada daripada log masuk.
 */
public class SesiAwalFilter extends OncePerRequestFilter {

    /** Satu-satunya senarai laluan yang dicipta sesi awal. Dipakai ujian dan semakan silang. */
    public static List<String> laluanDefault() {
        return List.of("/login", "/login/otp", "/daftar", "/lupa-kata-laluan",
                "/reset-kata-laluan", "/wajib-tukar-kata-laluan");
    }

    static boolean patutBinaSesi(String method, String laluan) {
        return "GET".equalsIgnoreCase(method) && laluan != null && laluanDefault().contains(laluan);
    }

    static String tanpaKonteks(HttpServletRequest req) {
        String uri = req.getRequestURI();
        String konteks = req.getContextPath();
        if (uri == null) return null;
        if (konteks != null && !konteks.isEmpty() && uri.startsWith(konteks)) {
            return uri.substring(konteks.length());
        }
        return uri;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !patutBinaSesi(request.getMethod(), tanpaKonteks(request));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        if (req.getSession(false) == null) {
            req.getSession(true);
        }
        chain.doFilter(req, res);
    }
}
