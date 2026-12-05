package com.samara.myapp.service;

import com.samara.myapp.domain.CapaianModul;
import com.samara.myapp.domain.Modul;
import com.samara.myapp.repo.CapaianModulRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class MenuService {
    private final CapaianModulRepository repo;

    public MenuService(CapaianModulRepository repo) { this.repo = repo; }

    @Transactional(readOnly = true)
    public List<MenuItem> build(Collection<String> roleKods, String path) {
        if (roleKods.isEmpty()) return List.of();

        Map<Long, Modul> moduls = new LinkedHashMap<>();
        Map<Long, Integer> order = new HashMap<>();

        for (CapaianModul c : repo.findByPerananKodIn(roleKods)) {
            Modul m = c.getModul();
            int s = c.getSusunan() != null ? c.getSusunan() : (m.getSusunan() != null ? m.getSusunan() : 0);
            moduls.put(m.getId(), m);
            order.merge(m.getId(), s, Math::min);
            Modul p = m.getParent();
            // Had kedalaman: lindungi daripada kitaran hierarki dalam data lama
            int kedalaman = 0;
            while (p != null && kedalaman++ < 20) {
                moduls.putIfAbsent(p.getId(), p);
                order.putIfAbsent(p.getId(), p.getSusunan() != null ? p.getSusunan() : 0);
                p = p.getParent();
            }
        }

        Map<Long, MenuItem> items = new HashMap<>();
        for (Modul m : moduls.values()) {
            items.put(m.getId(), new MenuItem(m.getKeterangan(), m.getUrl(), m.getIkon(), order.get(m.getId())));
        }
        List<MenuItem> roots = new ArrayList<>();
        for (Modul m : moduls.values()) {
            MenuItem item = items.get(m.getId());
            if (m.getParent() != null && items.containsKey(m.getParent().getId())) {
                items.get(m.getParent().getId()).getChildren().add(item);
            } else {
                roots.add(item);
            }
        }
        Comparator<MenuItem> cmp = Comparator.comparingInt(MenuItem::getOrder).thenComparing(MenuItem::getLabel);
        roots.sort(cmp);
        for (MenuItem r : roots) { sortAndMark(r, cmp, path); }
        return roots;
    }

    private boolean sortAndMark(MenuItem item, Comparator<MenuItem> cmp, String path) {
        item.getChildren().sort(cmp);
        boolean active = matches(item.getUrl(), path);
        for (MenuItem c : item.getChildren()) {
            if (sortAndMark(c, cmp, path)) active = true;
        }
        item.setActive(active);
        return active;
    }

    private boolean matches(String url, String path) {
        if (url == null || url.isBlank()) return false;
        if (url.equals("/")) return path.equals("/");
        return path.equals(url) || path.startsWith(url + "/");
    }
}
