package com.samara.myapp.security;

import com.samara.myapp.domain.Pengguna;
import com.samara.myapp.repo.PenggunaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WajibTukarKataLaluanFilterTest {

    @Mock PenggunaRepository repo;

    @AfterEach
    void bersih() {
        SecurityContextHolder.clearContext();
    }

    private void logMasuk(String nama) {
        var auth = new UsernamePasswordAuthenticationToken(nama, "x",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        var ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
    }

    private Pengguna pengguna(boolean wajib) {
        Pengguna p = new Pengguna();
        p.setNoPengenalan("admin");
        p.setMestiTukarKataLaluan(wajib);
        return p;
    }

    @Test
    void halamanLainDialihkanKeTukarKataLaluan() throws Exception {
        when(repo.findByNoPengenalan("admin")).thenReturn(Optional.of(pengguna(true)));
        logMasuk("admin");

        var req = new MockHttpServletRequest("GET", "/admin/pengguna");
        req.setServletPath("/admin/pengguna");
        var res = new MockHttpServletResponse();
        new WajibTukarKataLaluanFilter(repo).doFilter(req, res, new MockFilterChain());

        assertEquals("/wajib-tukar-kata-laluan", res.getRedirectedUrl());
    }

    @Test
    void halamanTukarDanFailStatikDibenarkan() throws Exception {
        logMasuk("admin");

        var req = new MockHttpServletRequest("GET", "/wajib-tukar-kata-laluan");
        req.setServletPath("/wajib-tukar-kata-laluan");
        var res = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        new WajibTukarKataLaluanFilter(repo).doFilter(req, res, chain);

        assertNull(res.getRedirectedUrl());
        assertNotNull(chain.getRequest(), "permintaan sepatutnya diteruskan");
    }

    @Test
    void semakanDisimpanDalamSesiSupayaTiadaQueryBerulang() throws Exception {
        when(repo.findByNoPengenalan("admin")).thenReturn(Optional.of(pengguna(true)));
        logMasuk("admin");
        var session = new MockHttpSession();
        var filter = new WajibTukarKataLaluanFilter(repo);

        for (int i = 0; i < 2; i++) {
            var req = new MockHttpServletRequest("GET", "/admin/pengguna");
            req.setServletPath("/admin/pengguna");
            req.setSession(session);
            var res = new MockHttpServletResponse();
            filter.doFilter(req, res, new MockFilterChain());
            assertEquals("/wajib-tukar-kata-laluan", res.getRedirectedUrl());
        }

        verify(repo, times(1)).findByNoPengenalan("admin");
    }

    @Test
    void cacheSesiDibuangSelepasKataLaluanDitukar() {
        var session = new MockHttpSession();
        session.setAttribute(WajibTukarKataLaluanFilter.ATTR_SESI, true);
        session.setAttribute(WajibTukarKataLaluanFilter.ATTR_NAMA, "admin");

        WajibTukarKataLaluanFilter.lupakan(session);

        assertNull(session.getAttribute(WajibTukarKataLaluanFilter.ATTR_SESI));
        assertNull(session.getAttribute(WajibTukarKataLaluanFilter.ATTR_NAMA));
    }

    @Test
    void penggunaBiasaLaluTanpaHalangan() throws Exception {
        when(repo.findByNoPengenalan("admin")).thenReturn(Optional.of(pengguna(false)));
        logMasuk("admin");

        var req = new MockHttpServletRequest("GET", "/admin/pengguna");
        req.setServletPath("/admin/pengguna");
        var res = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        new WajibTukarKataLaluanFilter(repo).doFilter(req, res, chain);

        assertNull(res.getRedirectedUrl());
        assertNotNull(chain.getRequest());
    }
}
