package com.samara.myapp.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

/** Tamatkan sesi Spring Security bagi sesuatu akaun (cth. selepas tukar kata laluan atau nyahaktif). */
@Service
public class SesiPenggunaService {
    private final SessionRegistry registry;

    public SesiPenggunaService(SessionRegistry registry) { this.registry = registry; }

    /**
     * @param kecuali sesi yang dikekalkan (biasanya sesi semasa); null untuk tamatkan semua
     * @return bilangan sesi yang ditamatkan
     */
    public int tamatkanSemua(String username, HttpSession kecuali) {
        int n = 0;
        for (Object principal : registry.getAllPrincipals()) {
            String nama = principal instanceof UserDetails ud ? ud.getUsername()
                    : principal instanceof Authentication a ? a.getName()
                    : String.valueOf(principal);
            if (!username.equals(nama)) continue;
            for (SessionInformation si : registry.getAllSessions(principal, false)) {
                if (kecuali != null && si.getSessionId().equals(kecuali.getId())) continue;
                si.expireNow();
                n++;
            }
        }
        return n;
    }
}
