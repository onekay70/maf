package com.samara.myapp.config;

import com.samara.myapp.audit.AuditTrailService;
import com.samara.myapp.repo.CapaianModulRepository;
import com.samara.myapp.repo.PenggunaRepository;
import com.samara.myapp.security.CaptchaLoginFilter;
import com.samara.myapp.security.MfaSuccessHandler;
import com.samara.myapp.security.WajibTukarKataLaluanFilter;
import com.samara.myapp.service.ActiveRoleService;
import com.samara.myapp.service.CaptchaService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /** Rantai 1: REST API. Stateless, JWT bearer, CORS, tanpa CSRF. Peranan ADMIN sahaja. */
    @Bean
    @Order(1)
    SecurityFilterChain apiChain(HttpSecurity http, JwtAuthenticationConverter jwtConverter, JsonMapper jsonMapper) throws Exception {
        http
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) -> tulisJson(req, res, jsonMapper, HttpStatus.UNAUTHORIZED,
                        "Tidak dibenarkan", "Sila log masuk dahulu atau gunakan token yang sah."))
                .accessDeniedHandler((req, res, ex) -> tulisJson(req, res, jsonMapper, HttpStatus.FORBIDDEN,
                        "Akses tidak dibenarkan", "Anda tidak mempunyai capaian untuk sumber ini.")))
            .securityMatcher("/api/**")
            .cors(Customizer.withDefaults())
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers(HttpMethod.OPTIONS, "/api/**").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                .anyRequest().hasRole("ADMIN"))
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(jwtConverter)));
        return http.build();
    }

    /** Tulis ralat API sebagai JSON problem+json supaya laluan /api/** tidak pernah pulangkan HTML. */
    private static void tulisJson(HttpServletRequest req, jakarta.servlet.http.HttpServletResponse res, JsonMapper jsonMapper,
                                  HttpStatus status, String tajuk, String mesej) throws IOException {
        String uri = req.getRequestURI();
        String konteks = req.getContextPath() == null ? "" : req.getContextPath();
        String laluan = uri != null && uri.startsWith(konteks) ? uri.substring(konteks.length()) : uri;
        ProblemDetail p = ProblemDetail.forStatusAndDetail(status, mesej);
        p.setTitle(tajuk);
        p.setType(URI.create("about:blank"));
        p.setProperty("path", laluan);
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        // JsonMapper bean Spring Boot 4 (Jackson 3) termasuk mixin ProblemDetail.
        res.getWriter().write(jsonMapper.writeValueAsString(p));
    }

    /**
     * Kawalan akses /admin/** mengikut CAPAIAN MODUL bagi peranan AKTIF (dibaca daripada database).
     * Peranan aktif ADMIN sentiasa dibenarkan (jaring keselamatan supaya admin tidak terkunci keluar).
     */
    @Bean
    @Qualifier("modulAccess")
    AuthorizationManager<RequestAuthorizationContext> modulAccess(ActiveRoleService activeRole,
                                                                  CapaianModulRepository capaianRepo) {
        return (authSupplier, ctx) -> {
            Authentication a = authSupplier.get();
            if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) {
                return new AuthorizationDecision(false);
            }
            HttpServletRequest req = ctx.getRequest();
            Optional<String> aktif = activeRole.aktif(req.getSession(false), a);
            if (aktif.isEmpty()) return new AuthorizationDecision(false);
            if ("ADMIN".equals(aktif.get())) return new AuthorizationDecision(true);

            String path = req.getServletPath();
            // Profil Saya, carian global dan dokumentasi terbuka kepada semua peranan aktif,
            // walaupun tiada baris menu dalam capaian_modul.
            if (path.equals("/admin/profil") || path.startsWith("/admin/profil/")
                    || path.equals("/admin/carian") || path.startsWith("/admin/carian/")
                    || path.equals("/admin/dokumentasi") || path.startsWith("/admin/dokumentasi/")) {
                return new AuthorizationDecision(true);
            }
            boolean dibenarkan = capaianRepo.urlByPerananKod(aktif.get()).stream()
                    .filter(u -> u != null && u.length() > 1)
                    .anyMatch(u -> path.equals(u) || path.startsWith(u.endsWith("/") ? u : u + "/"));
            return new AuthorizationDecision(dibenarkan);
        };
    }

    /** Hanya peranan AKTIF ADMIN (dibaca daripada database). Digunakan untuk Swagger. */
    @Bean
    @Qualifier("adminAktif")
    AuthorizationManager<RequestAuthorizationContext> adminAktif(ActiveRoleService activeRole) {
        return (authSupplier, ctx) -> {
            Authentication a = authSupplier.get();
            if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) {
                return new AuthorizationDecision(false);
            }
            boolean admin = activeRole.aktif(ctx.getRequest().getSession(false), a).map("ADMIN"::equals).orElse(false);
            return new AuthorizationDecision(admin);
        };
    }

    /** Rantai 2: aplikasi web (sesi + borang + MFA + captcha + had percubaan + peranan aktif). */
    @Bean
    @Order(2)
    SecurityFilterChain webChain(HttpSecurity http, MfaSuccessHandler mfaSuccessHandler,
                                 CaptchaService captcha, AuditTrailService audit,
                                 SessionRegistry sessionRegistry, PenggunaRepository penggunaRepo,
                                 @Qualifier("modulAccess") AuthorizationManager<RequestAuthorizationContext> modulAccess,
                                 @Qualifier("adminAktif") AuthorizationManager<RequestAuthorizationContext> adminAktif) throws Exception {
        AuthenticationFailureHandler failure = (req, res, ex) -> {
            String sasaran = ex instanceof DisabledException ? "/login?nyahaktif"
                    : ex instanceof LockedException ? "/login?terkunci"
                    : "/login?error";
            res.sendRedirect(req.getContextPath() + sasaran);
        };

        http
            .cors(Customizer.withDefaults())
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/tentang", "/katalog", "/katalog/**", "/post", "/post/**", "/uploads/**",
                        "/login", "/login/otp", "/login/otp/**", "/daftar", "/aktifkan", "/sahkan-emel",
                        "/lupa-kata-laluan", "/reset-kata-laluan", "/error",
                        "/actuator/health", "/actuator/health/**").permitAll()
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").access(adminAktif)
                .requestMatchers("/admin/**").access(modulAccess)
                .anyRequest().authenticated())
            .formLogin(f -> f
                .loginPage("/login")
                .successHandler(mfaSuccessHandler)
                .failureHandler(failure)
                .permitAll())
            .logout(l -> l
                .logoutSuccessUrl("/")
                .addLogoutHandler((req, res, auth) -> {
                    if (auth != null) audit.catatSebagai(auth.getName(), "LOGOUT", null, null, null);
                })
                .deleteCookies("JSESSIONID")
                .permitAll())
            .sessionManagement(s -> s
                .sessionFixation(f -> f.migrateSession())
                .maximumSessions(3)
                    .sessionRegistry(sessionRegistry)
                    .expiredUrl("/login?expired"))
            .addFilterBefore(new CaptchaLoginFilter(captcha), UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(new WajibTukarKataLaluanFilter(penggunaRepo), AuthorizationFilter.class);
        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") String origins) {
        List<String> allowed = Arrays.stream(origins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(allowed);
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        c.setAllowCredentials(false);
        c.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource src = new UrlBasedCorsConfigurationSource();
        src.registerCorsConfiguration("/api/**", c);
        return src;
    }

    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    /** Registry sesi: had 3 sesi serentak + membolehkan sesi lain ditamatkan. */
    @Bean
    SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration cfg) throws Exception {
        return cfg.getAuthenticationManager();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
