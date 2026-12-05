package com.samara.myapp.service;

import com.samara.myapp.domain.CapaianModul;
import com.samara.myapp.domain.Modul;
import com.samara.myapp.repo.CapaianModulRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MenuServiceTest {

    @Mock CapaianModulRepository repo;

    private Modul modul(Long id, String label, String url, Modul induk) {
        Modul m = new Modul();
        m.setId(id);
        m.setKod("M" + id);
        m.setKeterangan(label);
        m.setUrl(url);
        m.setIkon("bi bi-circle");
        m.setSusunan(1);
        m.setParent(induk);
        return m;
    }

    private CapaianModul capaian(Modul m) {
        CapaianModul c = new CapaianModul();
        c.setModul(m);
        c.setSusunan(1);
        return c;
    }

    @Test
    void indukDitambahSebagaiKumpulanMenu() {
        Modul induk = modul(10L, "Pentadbiran", null, null);
        Modul anak = modul(11L, "Pengguna", "/admin/pengguna", induk);
        when(repo.findByPerananKodIn(any())).thenReturn(List.of(capaian(anak)));

        List<MenuItem> roots = new MenuService(repo).build(List.of("ADMIN"), "/admin/pengguna");

        assertEquals(1, roots.size());
        assertEquals("Pentadbiran", roots.get(0).getLabel());
        assertEquals(1, roots.get(0).getChildren().size());
        assertTrue(roots.get(0).isActive());
    }

    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void kitaranHierarkiTidakMenggantung() {
        Modul a = modul(1L, "A", "/admin/a", null);
        Modul b = modul(2L, "B", "/admin/b", null);
        a.setParent(b);
        b.setParent(a);
        when(repo.findByPerananKodIn(any())).thenReturn(List.of(capaian(a)));

        List<MenuItem> roots = new MenuService(repo).build(List.of("ADMIN"), "/admin/a");

        assertTrue(roots.size() <= 2, "menu mesti selesai tanpa gelung tak terhingga");
    }
}
