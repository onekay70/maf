package com.example.myapp.config;

import com.example.myapp.audit.AuditTrailService;
import com.example.myapp.security.CapaianAuthorizationManager;
import com.example.myapp.security.CaptchaLoginFilter;
import com.example.myapp.security.MfaSuccessHandler;
import com.example.myapp.service.CaptchaService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /** Rantai 1: REST API. Stateless, JWT bearer, CORS, tanpa CSRF. Peranan ADMIN sahaja. */
    @Bean
    @Order(1)
    SecurityFilterChain apiChain(HttpSecurity http, JwtAuthenticationConverter jwtConverter) throws Exception {
        http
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

    /** Rantai 2: aplikasi web. /admin/** dikawal oleh Capaian Modul untuk peranan aktif. */
    @Bean
    @Order(2)
    SecurityFilterChain webChain(HttpSecurity http, MfaSuccessHandler mfaSuccessHandler,
                                 CaptchaService captcha, AuditTrailService audit,
                                 CapaianAuthorizationManager capaian) throws Exception {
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
                        "/login", "/login/otp", "/login/otp/**", "/daftar", "/aktifkan",
                        "/lupa-kata-laluan", "/reset-kata-laluan", "/error").permitAll()
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").hasRole("ADMIN")
                .requestMatchers("/admin/**").access(capaian)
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
                    .expiredUrl("/login?expired"))
            .addFilterBefore(new CaptchaLoginFilter(captcha), UsernamePasswordAuthenticationFilter.class);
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

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration cfg) throws Exception {
        return cfg.getAuthenticationManager();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
