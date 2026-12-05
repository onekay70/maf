package com.example.myapp.web;

import com.example.myapp.security.SesiAttr;
import com.example.myapp.service.MenuService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice
public class GlobalModelAdvice {
    private final MenuService menuService;

    public GlobalModelAdvice(MenuService menuService) { this.menuService = menuService; }

    @ModelAttribute
    public void globals(Authentication auth, HttpServletRequest req, Model model) {
        if (auth == null || auth instanceof AnonymousAuthenticationToken) return;
        model.addAttribute("currentUser", auth.getName());
        List<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .toList();
        String path = req.getRequestURI().substring(req.getContextPath().length());
        model.addAttribute("menu", menuService.build(roles, path));
        model.addAttribute("perananAktif", roles.isEmpty() ? null : roles.get(0));

        HttpSession s = req.getSession(false);
        if (s != null) {
            model.addAttribute("perananSemua", s.getAttribute(SesiAttr.PERANAN_SEMUA));
            model.addAttribute("impersonator", s.getAttribute(SesiAttr.IMPERSONATOR));
        }
    }
}
