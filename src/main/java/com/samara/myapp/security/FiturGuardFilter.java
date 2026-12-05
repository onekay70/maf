package com.samara.myapp.security;

import com.samara.myapp.service.TetapanSistemService;
import com.samara.myapp.service.TetapanSistemService.Fitur;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/** Memulangkan 404 bagi fungsi yang dimatikan (Tetapan Sistem / pintu yml). Berjalan sebelum Spring Security. */
public class FiturGuardFilter extends OncePerRequestFilter {
    private final TetapanSistemService tetapan;
    private final List<String> sokonganLaluan;

    public FiturGuardFilter(TetapanSistemService tetapan, String sokonganLaluan) {
        this.tetapan = tetapan;
        this.sokonganLaluan = Arrays.stream(sokonganLaluan.split(",")).map(String::trim)
                .filter(s -> s.startsWith("/")).toList();
    }

    private static boolean cocok(String path, String awalan) {
        return path.equals(awalan) || path.startsWith(awalan + "/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String p = req.getServletPath();
        boolean tutup =
                (cocok(p, "/admin/penjana") && !tetapan.aktif(Fitur.PENJANA))
             || ((cocok(p, "/v3/api-docs") || cocok(p, "/swagger-ui") || p.equals("/swagger-ui.html"))
                    && !tetapan.aktif(Fitur.SWAGGER))
             || (sokonganLaluan.stream().anyMatch(x -> cocok(p, x)) && !tetapan.aktif(Fitur.SOKONGAN));
        if (tutup) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        chain.doFilter(req, res);
    }
}
