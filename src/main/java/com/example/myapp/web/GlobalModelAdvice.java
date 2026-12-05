package com.example.myapp.web;

import com.example.myapp.repo.PerananRepository;
import com.example.myapp.security.SokonganSession;
import com.example.myapp.service.ActiveRoleService;
import com.example.myapp.service.MenuService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@ControllerAdvice
public class GlobalModelAdvice {
    private final MenuService menuService;
    private final ActiveRoleService activeRole;
    private final PerananRepository perananRepo;

    public GlobalModelAdvice(MenuService menuService, ActiveRoleService activeRole, PerananRepository perananRepo) {
        this.menuService = menuService;
        this.activeRole = activeRole;
        this.perananRepo = perananRepo;
    }

    @ModelAttribute
    public void globals(Authentication auth, HttpServletRequest req, Model model) {
        if (auth == null || auth instanceof AnonymousAuthenticationToken) return;
        model.addAttribute("currentUser", auth.getName());

        HttpSession session = req.getSession(false);
        List<String> roles = activeRole.roles(auth);
        Optional<String> aktif = activeRole.aktif(session, auth);
        model.addAttribute("perananAktif", aktif.orElse(null));
        if (roles.size() > 1) {
            model.addAttribute("perananList", perananRepo.findByKodIn(roles));
        }

        // Sepanduk mod sokongan
        if (session != null && session.getAttribute(SokonganSession.ATTR_ASAL) != null) {
            model.addAttribute("sokongan", Map.of(
                    "target", String.valueOf(session.getAttribute(SokonganSession.ATTR_TARGET)),
                    "sebab", String.valueOf(session.getAttribute(SokonganSession.ATTR_SEBAB))));
        }

        String path = req.getRequestURI().substring(req.getContextPath().length());
        // Menu hanya mengikut peranan AKTIF supaya menu antara peranan tidak bercampur
        model.addAttribute("menu", aktif.map(a -> menuService.build(List.of(a), path)).orElse(List.of()));
    }
}
