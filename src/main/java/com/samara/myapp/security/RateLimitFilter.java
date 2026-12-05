package com.samara.myapp.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Had kadar mudah (dalam memori, setiap instans) bagi permintaan POST ke laluan sensitif:
 * maksimum N permintaan setiap tetingkap bagi setiap IP dan setiap laluan.
 * IP diambil daripada request.getRemoteAddr(); di belakang proxy set server.forward-headers-strategy=framework.
 */
public class RateLimitFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    private final List<String> laluan;
    private final int maks;
    private final long tetingkapMs;
    private final Map<String, Deque<Long>> peta = new ConcurrentHashMap<>();

    public RateLimitFilter(String laluan, int maks, int tetingkapSaat) {
        this.laluan = Arrays.stream(laluan.split(",")).map(String::trim).filter(s -> s.startsWith("/")).toList();
        this.maks = maks;
        this.tetingkapMs = tetingkapSaat * 1000L;
    }

    private String padan(String path) {
        for (String l : laluan) if (path.equals(l) || path.startsWith(l + "/")) return l;
        return null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String rule = "POST".equalsIgnoreCase(req.getMethod()) ? padan(req.getServletPath()) : null;
        if (rule == null) {
            chain.doFilter(req, res);
            return;
        }
        long now = System.currentTimeMillis();
        String kunci = req.getRemoteAddr() + "|" + rule;
        Deque<Long> dq = peta.computeIfAbsent(kunci, k -> new ArrayDeque<>());
        boolean ditolak;
        long cuba = 1;
        synchronized (dq) {
            while (!dq.isEmpty() && now - dq.peekFirst() > tetingkapMs) dq.pollFirst();
            ditolak = dq.size() >= maks;
            if (ditolak) cuba = Math.max(1, (tetingkapMs - (now - dq.peekFirst()) + 999) / 1000);
            else dq.addLast(now);
        }
        if (peta.size() > 5000) {
            peta.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    return e.getValue().isEmpty() || now - e.getValue().peekLast() > tetingkapMs;
                }
            });
        }
        if (ditolak) {
            log.warn("Had kadar dicapai: {} {}", req.getRemoteAddr(), rule);
            res.setStatus(429);
            res.setHeader("Retry-After", String.valueOf(cuba));
            res.setContentType("text/plain; charset=UTF-8");
            res.getOutputStream().write(("Terlalu banyak permintaan. Sila cuba lagi dalam " + cuba + " saat.")
                    .getBytes(StandardCharsets.UTF_8));
            return;
        }
        chain.doFilter(req, res);
    }
}
