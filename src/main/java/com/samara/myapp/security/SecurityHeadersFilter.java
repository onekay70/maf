package com.samara.myapp.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Header tambahan: Referrer-Policy, Permissions-Policy, COOP dan Content-Security-Policy.
 * Mod CSP: off | report-only (lalai; tidak memecahkan halaman) | enforce.
 * Header lalai Spring Security (nosniff, X-Frame-Options, HSTS pada HTTPS) kekal.
 */
public class SecurityHeadersFilter extends OncePerRequestFilter {
    private final String cspHeader;
    private final String cspNilai;

    public SecurityHeadersFilter(String mode, String cdn) {
        String m = mode == null ? "report-only" : mode.trim().toLowerCase();
        String sumber = cdn == null || cdn.isBlank() ? "" : " " + cdn.trim();
        this.cspNilai = "default-src 'self'; "
                + "script-src 'self' 'unsafe-inline'" + sumber + " https://challenges.cloudflare.com; "
                + "style-src 'self' 'unsafe-inline'" + sumber + "; "
                + "img-src 'self' data: blob:; "
                + "font-src 'self' data:" + sumber + "; "
                + "frame-src https://challenges.cloudflare.com; "
                + "connect-src 'self'; "
                + "object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'self'";
        this.cspHeader = switch (m) {
            case "enforce" -> "Content-Security-Policy";
            case "off" -> null;
            default -> "Content-Security-Policy-Report-Only";
        };
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        res.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
        res.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=(), payment=()");
        res.setHeader("Cross-Origin-Opener-Policy", "same-origin");
        if (cspHeader != null) res.setHeader(cspHeader, cspNilai);
        chain.doFilter(req, res);
    }
}
