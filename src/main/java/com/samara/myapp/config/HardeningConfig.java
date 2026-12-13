package com.samara.myapp.config;

import com.samara.myapp.security.FiturGuardFilter;
import com.samara.myapp.security.RateLimitFilter;
import com.samara.myapp.security.SecurityHeadersFilter;
import com.samara.myapp.security.SesiAwalFilter;
import com.samara.myapp.service.TetapanSistemService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/** Mendaftar penapis pengerasan. Semuanya berjalan SEBELUM rantaian Spring Security (-100). */
@Configuration
public class HardeningConfig {

    @Bean
    FilterRegistrationBean<SecurityHeadersFilter> securityHeadersFilter(
            @Value("${app.security.csp-mode:report-only}") String mode,
            @Value("${app.security.csp-cdn:https://cdn.jsdelivr.net}") String cdn) {
        var r = new FilterRegistrationBean<>(new SecurityHeadersFilter(mode, cdn));
        r.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return r;
    }

    @Bean
    FilterRegistrationBean<FiturGuardFilter> fiturGuardFilter(
            TetapanSistemService tetapan,
            @Value("${app.fitur.sokongan-laluan:/sokongan,/admin/sokongan}") String sokonganLaluan) {
        var r = new FilterRegistrationBean<>(new FiturGuardFilter(tetapan, sokonganLaluan));
        r.setOrder(Ordered.HIGHEST_PRECEDENCE + 20);
        return r;
    }

    @Bean
    FilterRegistrationBean<SesiAwalFilter> sesiAwalFilter() {
        var r = new FilterRegistrationBean<>(new SesiAwalFilter());
        r.setOrder(Ordered.HIGHEST_PRECEDENCE + 5);
        return r;
    }

    @Bean
    FilterRegistrationBean<RateLimitFilter> rateLimitFilter(
            @Value("${app.ratelimit.laluan:/login,/daftar,/lupa-kata-laluan,/reset-kata-laluan,/aktifkan,/api/auth}") String laluan,
            @Value("${app.ratelimit.maks:30}") int maks,
            @Value("${app.ratelimit.tetingkap-saat:60}") int tetingkap) {
        var r = new FilterRegistrationBean<>(new RateLimitFilter(laluan, maks, tetingkap));
        r.setOrder(Ordered.HIGHEST_PRECEDENCE + 30);
        return r;
    }
}
