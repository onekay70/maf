package com.samara.myapp.web;

import com.samara.myapp.audit.AuditTrailService;
import com.samara.myapp.domain.Pengguna;
import com.samara.myapp.repo.PenggunaRepository;
import com.samara.myapp.service.SesiPenggunaService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WajibTukarKataLaluanControllerTest {

    @Mock PenggunaRepository repo;
    @Mock PasswordEncoder encoder;
    @Mock AuditTrailService audit;
    @Mock SesiPenggunaService sesi;
    @Mock Authentication auth;
    @Mock HttpSession session;

    private WajibTukarKataLaluanController controller() {
        return new WajibTukarKataLaluanController(repo, encoder, audit, sesi);
    }

    private Pengguna pengguna(boolean wajib) {
        Pengguna p = new Pengguna();
        p.setId(7L);
        p.setNoPengenalan("admin");
        p.setNama("Administrator");
        p.setKataLaluan("$2a$hash");
        p.setMestiTukarKataLaluan(wajib);
        return p;
    }

    private TukarKataLaluanForm form(String semasa, String baharu, String sahih) {
        TukarKataLaluanForm f = new TukarKataLaluanForm();
        f.setKataLaluanSemasa(semasa);
        f.setKataLaluanBaharu(baharu);
        f.setSahihKataLaluanBaharu(sahih);
        return f;
    }

    @Test
    void halamanHanyaUntukAkaunYangWajibTukar() {
        when(auth.getName()).thenReturn("admin");
        when(repo.findByNoPengenalan("admin")).thenReturn(Optional.of(pengguna(false)));

        String view = controller().halaman(auth, new ExtendedModelMap());

        assertEquals("redirect:/dashboard", view);
    }

    @Test
    void tukarBerjayaMembersihkanTandaDanSesi() {
        Pengguna p = pengguna(true);
        when(auth.getName()).thenReturn("admin");
        when(repo.findByNoPengenalan("admin")).thenReturn(Optional.of(p));
        when(encoder.matches("admin123", "$2a$hash")).thenReturn(true);
        when(encoder.encode("rahsia-baharu-123")).thenReturn("$2a$hash-baru");
        when(sesi.tamatkanSemua("admin", session)).thenReturn(2);

        TukarKataLaluanForm f = form("admin123", "rahsia-baharu-123", "rahsia-baharu-123");
        BindingResult br = new BeanPropertyBindingResult(f, "form");
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        String view = controller().tukar(f, br, auth, session, ra);

        assertEquals("redirect:/dashboard", view);
        assertFalse(p.isMestiTukarKataLaluan(), "tanda mesti dibuang selepas tukar");
        assertEquals("$2a$hash-baru", p.getKataLaluan());
        verify(repo).save(p);
        assertTrue(String.valueOf(ra.getFlashAttributes().get("msg")).contains("2 sesi lain"));
    }

    @Test
    void kataLaluanSemasaSalahKekalDiHalaman() {
        Pengguna p = pengguna(true);
        when(auth.getName()).thenReturn("admin");
        when(repo.findByNoPengenalan("admin")).thenReturn(Optional.of(p));
        when(encoder.matches("salah", "$2a$hash")).thenReturn(false);

        TukarKataLaluanForm f = form("salah", "rahsia-baharu-123", "rahsia-baharu-123");
        BindingResult br = new BeanPropertyBindingResult(f, "form");

        String view = controller().tukar(f, br, auth, session, new RedirectAttributesModelMap());

        assertEquals("auth/wajib-tukar-kata-laluan", view);
        assertTrue(br.hasFieldErrors("kataLaluanSemasa"));
        assertTrue(p.isMestiTukarKataLaluan(), "tanda kekal jika kata laluan tidak ditukar");
        verify(repo, never()).save(any());
        verify(audit, never()).catatSebagai(anyString(), anyString(), any(), any(), any());
    }
}
