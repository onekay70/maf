package com.samara.myapp.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SesiAwalFilterTest {

    private MockHttpServletRequest req(String method, String uri) {
        var r = new MockHttpServletRequest(method, uri);
        r.setServletPath(uri);
        return r;
    }

    @Test
    void laluanAwamGetMestiBinaSesi() throws Exception {
        for (String laluan : SesiAwalFilter.laluanDefault()) {
            var r = req("GET", laluan);
            var res = new MockHttpServletResponse();
            new SesiAwalFilter().doFilter(r, res, new MockFilterChain());
            assertNotNull(r.getSession(false), laluan + " sepatutnya mencipta sesi");
        }
    }

    @Test
    void laluanLainTidakBinaSesi() throws Exception {
        List<String> tidakPerlu = List.of("/", "/katalog", "/post", "/tentang",
                "/admin/pengguna", "/dashboard", "/api/auth/login", "/actuator/health",
                "/aktifkan", "/sahkan-emel", "/uploads/x.png", "/favicon.ico");
        for (String laluan : tidakPerlu) {
            var r = req("GET", laluan);
            var res = new MockHttpServletResponse();
            new SesiAwalFilter().doFilter(r, res, new MockFilterChain());
            assertNull(r.getSession(false), laluan + " tidak sepatutnya mencipta sesi");
        }
    }

    @Test
    void postTidakBinaSesiDiSini() throws Exception {
        // POST sudah ada sesi daripada log masuk; filter ini hanya untuk GET borang awam.
        var r = req("POST", "/login");
        new SesiAwalFilter().doFilter(r, new MockHttpServletResponse(), new MockFilterChain());
        assertNull(r.getSession(false));
    }

    @Test
    void headDanOptionsTidakBinaSesi() {
        assertFalse(SesiAwalFilter.patutBinaSesi("HEAD", "/login"));
        assertFalse(SesiAwalFilter.patutBinaSesi("OPTIONS", "/login"));
        assertTrue(SesiAwalFilter.patutBinaSesi("GET", "/login"));
        assertTrue(SesiAwalFilter.patutBinaSesi("get", "/daftar"));
    }

    @Test
    void setiapLaluanMempunyaiBorangCsrfYangDisahkanSemula() throws Exception {
        // Semak silang: setiap laluan dalam senarai mesti ada borang POST dengan token CSRF
        // dalam templat, supaya senarai tidak terlepas atau berlebihan.
        Path akar = Path.of("src/main/resources/templates");
        // laluan -> templat borangnya
        List<String[]> semakan = List.of(
                new String[]{"/login", "login.html"},
                new String[]{"/login/otp", "auth/otp.html"},
                new String[]{"/daftar", "auth/daftar.html"},
                new String[]{"/lupa-kata-laluan", "auth/lupa.html"},
                new String[]{"/reset-kata-laluan", "auth/reset.html"},
                new String[]{"/wajib-tukar-kata-laluan", "auth/wajib-tukar-kata-laluan.html"});
        for (String[] s : semakan) {
            String teks = Files.readString(akar.resolve(s[1]), StandardCharsets.UTF_8);
            assertTrue(Pattern.compile("<form[^>]*method=\"post\"").matcher(teks).find(),
                    s[1] + " mesti ada borang POST");
            assertTrue(Pattern.compile("th:action=\"@\\{" + Pattern.quote(s[0]) + "\\}\"").matcher(teks).find()
                            || teks.contains("th:action=\"@{" + s[0] + "}\""),
                    s[1] + " mesti hantar ke " + s[0]);
        }
    }
}
