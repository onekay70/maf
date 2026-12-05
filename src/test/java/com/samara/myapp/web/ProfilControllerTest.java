package com.samara.myapp.web;

import com.samara.myapp.audit.AuditTrailService;
import com.samara.myapp.domain.Pengguna;
import com.samara.myapp.repo.PenggunaRepository;
import com.samara.myapp.service.AkaunService;
import com.samara.myapp.service.EmelService;
import com.samara.myapp.service.SesiPenggunaService;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfilControllerTest {

    @Mock PenggunaRepository repo;
    @Mock PasswordEncoder encoder;
    @Mock AuditTrailService audit;
    @Mock AkaunService akaun;
    @Mock EmelService emel;
    @Mock SesiPenggunaService sesi;
    @Mock Authentication auth;

    private ProfilController controller() {
        return new ProfilController(repo, encoder, audit, akaun, emel, sesi);
    }

    private Pengguna pengguna() {
        Pengguna p = new Pengguna();
        p.setId(7L);
        p.setNoPengenalan("900101");
        p.setNama("Ali");
        p.setEmel("ali@example.com");
        p.setKataLaluan("$2a$hash");
        p.setAktif(true);
        return p;
    }

    private ProfilForm form(String nama, String emel, String kataLaluanSemasa) {
        ProfilForm f = new ProfilForm();
        f.setNama(nama);
        f.setEmel(emel);
        f.setKataLaluanSemasa(kataLaluanSemasa);
        return f;
    }

    @Test
    void simpanMerekodAuditDenganTindakanDanEntitiBetul() {
        Pengguna p = pengguna();
        when(auth.getName()).thenReturn("900101");
        when(repo.findByNoPengenalan("900101")).thenReturn(Optional.of(p));

        ProfilForm f = form("Ali Baru", "ali@example.com", null);
        BindingResult br = new BeanPropertyBindingResult(f, "form");

        String view = controller().simpan(f, br, auth, new ExtendedModelMap(), new RedirectAttributesModelMap());

        assertEquals("redirect:/admin/profil", view);
        verify(audit).catatSebagai(eq("900101"), eq("UBAH_PROFIL"), eq("PENGGUNA"), eq("7"), isNull());
        verify(repo).save(p);
        assertEquals("Ali Baru", p.getNama());
    }

    @Test
    void tukarEmelTanpaKataLaluanSemasaDitolak() {
        Pengguna p = pengguna();
        when(auth.getName()).thenReturn("900101");
        when(repo.findByNoPengenalan("900101")).thenReturn(Optional.of(p));

        ProfilForm f = form("Ali", "baru@example.com", null);
        BindingResult br = new BeanPropertyBindingResult(f, "form");

        String view = controller().simpan(f, br, auth, new ExtendedModelMap(), new RedirectAttributesModelMap());

        assertEquals("profil/index", view);
        assertTrue(br.hasFieldErrors("kataLaluanSemasa"));
        verify(repo, never()).save(any());
        verify(akaun, never()).mintaTukarEmel(any(), anyString());
        assertEquals("ali@example.com", p.getEmel());
    }

    @Test
    void tukarEmelDenganKataLaluanBetulMenghantarPengesahan() {
        Pengguna p = pengguna();
        when(auth.getName()).thenReturn("900101");
        when(repo.findByNoPengenalan("900101")).thenReturn(Optional.of(p));
        when(encoder.matches("rahsia123", "$2a$hash")).thenReturn(true);
        when(akaun.mintaTukarEmel(p, "baru@example.com")).thenReturn("token-uji");

        ProfilForm f = form("Ali", "baru@example.com", "rahsia123");
        BindingResult br = new BeanPropertyBindingResult(f, "form");

        String view = controller().simpan(f, br, auth, new ExtendedModelMap(), new RedirectAttributesModelMap());

        assertEquals("redirect:/admin/profil", view);
        assertEquals("ali@example.com", p.getEmel(), "emel lama kekal sehingga disahkan");
        verify(akaun).mintaTukarEmel(p, "baru@example.com");
        verify(emel).hantarTukarEmel(p, "baru@example.com", "token-uji");
    }
}
