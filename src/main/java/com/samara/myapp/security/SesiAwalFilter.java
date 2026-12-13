package com.samara.myapp.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Pastikan sesi dicipta sebelum Thymeleaf menulis. Tanpa ini, kepala halaman yang
 * besar (CSS kaca) boleh mengkomit respons sebelum token CSRF memerlukan sesi.
 */
public class SesiAwalFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String konteks = request.getContextPath() == null ? "" : request.getContextPath();
        String laluan = uri != null && uri.startsWith(konteks) ? uri.substring(konteks.length()) : uri;
        if (laluan == null) return true;
        return laluan.startsWith("/api/") || laluan.startsWith("/actuator/")
                || laluan.startsWith("/uploads/") || laluan.startsWith("/css")
                || laluan.startsWith("/js") || laluan.startsWith("/favicon");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        req.getSession(true);
        chain.doFilter(req, res);
    }
}
