package com.example.myapp.security;

import com.example.myapp.domain.CapaianModul;
import com.example.myapp.repo.CapaianModulRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Benarkan URL /admin/** hanya jika peranan AKTIF pengguna ada capaian kepada modul yang URL-nya
 * sepadan (sama, atau bermula dengan url + "/"). Peranan ADMIN sentiasa dibenarkan (elak terkunci keluar).
 * Senarai URL dicache 30 saat.
 */
@Component
public class CapaianAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {
    private static final long TTL_MS = 30_000;
    private record Entri(Set<String> urls, long tamat) {}

    private final CapaianModulRepository repo;
    private final Map<String, Entri> cache = new ConcurrentHashMap<>();

    public CapaianAuthorizationManager(CapaianModulRepository repo) { this.repo = repo; }

    public AuthorizationDecision authorize(Supplier<? extends Authentication> supplier, RequestAuthorizationContext ctx) {
        Authentication a = supplier.get();
        if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) {
            return new AuthorizationDecision(false);
        }
        List<String> roles = a.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(s -> s.startsWith("ROLE_"))
                .map(s -> s.substring(5)).sorted().toList();
        if (roles.isEmpty()) return new AuthorizationDecision(false);
        if (roles.contains("ADMIN")) return new AuthorizationDecision(true);

        var req = ctx.getRequest();
        String path = req.getRequestURI().substring(req.getContextPath().length());
        boolean ok = urlBenar(roles).stream().anyMatch(u -> path.equals(u) || path.startsWith(u + "/"));
        return new AuthorizationDecision(ok);
    }

    /** Serasi dengan versi Spring Security yang masih menggunakan check(). */
    public AuthorizationDecision check(Supplier<Authentication> supplier, RequestAuthorizationContext ctx) {
        return authorize(supplier, ctx);
    }

    private Set<String> urlBenar(List<String> roles) {
        String key = String.join(",", roles);
        Entri e = cache.get(key);
        long now = System.currentTimeMillis();
        if (e != null && e.tamat() > now) return e.urls();
        Set<String> urls = new HashSet<>();
        for (CapaianModul c : repo.findByPerananKodIn(roles)) {
            String u = c.getModul().getUrl();
            if (u != null && !u.isBlank() && !u.equals("/")) urls.add(u);
        }
        cache.put(key, new Entri(urls, now + TTL_MS));
        return urls;
    }
}
