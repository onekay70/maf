package com.example.myapp.security;

import com.example.myapp.service.CaptchaService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Sahkan captcha sebelum UsernamePasswordAuthenticationFilter memproses POST /login. */
public class CaptchaLoginFilter extends OncePerRequestFilter {
    private final CaptchaService captcha;

    public CaptchaLoginFilter(CaptchaService captcha) { this.captcha = captcha; }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        return !("POST".equalsIgnoreCase(req.getMethod()) && "/login".equals(req.getServletPath()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        if (!captcha.sahkan(req)) {
            res.sendRedirect(req.getContextPath() + "/login?captcha");
            return;
        }
        chain.doFilter(req, res);
    }
}
