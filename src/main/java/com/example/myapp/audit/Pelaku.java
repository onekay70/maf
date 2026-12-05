package com.example.myapp.audit;

import com.example.myapp.security.SokonganSession;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Siapa yang melakukan tindakan? Dalam mod sokongan: pentadbir sebenar, bukan pengguna yang disokong. */
public final class Pelaku {
    private Pelaku() {}

    public static String semasa() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) return "SYSTEM";
        String nama = a.getName();
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes s) {
            HttpSession ses = s.getRequest().getSession(false);
            if (ses != null && ses.getAttribute(SokonganSession.ATTR_ASAL) instanceof Authentication asal) {
                String x = asal.getName() + " (sokongan: " + nama + ")";
                return x.length() > 50 ? x.substring(0, 50) : x;
            }
        }
        return nama;
    }
}
