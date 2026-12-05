package com.example.myapp.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/** Mengurus "peranan aktif": Authentication hanya membawa SATU peranan supaya menu & capaian tidak bercampur. */
@Component
public class PerananSesiService {
    private final HttpSessionSecurityContextRepository repo = new HttpSessionSecurityContextRepository();

    public List<String> daripada(Authentication a) {
        return a.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(s -> s.startsWith("ROLE_"))
                .map(s -> s.substring(5))
                .sorted()
                .toList();
    }

    public Authentication denganPeranan(Authentication asal, String kod) {
        List<SimpleGrantedAuthority> auth = kod == null ? List.of() : List.of(new SimpleGrantedAuthority("ROLE_" + kod));
        UsernamePasswordAuthenticationToken t =
                UsernamePasswordAuthenticationToken.authenticated(asal.getPrincipal(), null, auth);
        t.setDetails(asal.getDetails());
        return t;
    }

    public void tetapkan(HttpServletRequest req, HttpServletResponse res, Authentication auth) {
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
        repo.saveContext(ctx, req, res);
    }
}
