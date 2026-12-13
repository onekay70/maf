package com.samara.myapp.penjana;

import com.samara.myapp.audit.AuditTrailService;
import com.samara.myapp.service.ActiveRoleService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

/**
 * Ujian regresi respons {@code /admin/penjana/import-jadual}.
 *
 * <p>Respons mesti membawa nama entiti dan senarai lajur yang diimport. Tanpa medan
 * {@code entiti}, skrin Penjana mengisi medan entiti dengan "undefined".
 */
@ExtendWith(MockitoExtension.class)
class PenjanaControllerImportTest {

    @Mock PenjanaService svc;
    @Mock ActiveRoleService activeRole;
    @Mock AuditTrailService audit;
    @Mock Authentication auth;
    @Mock HttpSession session;

    private static LajurForm lajur(String nama, String label) {
        LajurForm l = new LajurForm();
        l.setNama(nama);
        l.setLabel(label);
        l.setJenis("STRING");
        return l;
    }

    private PenjanaController controller() {
        return new PenjanaController(svc, activeRole, audit);
    }

    @Test
    void responsImportJadualMembawaNamaEntitiDanLajur() {
        when(activeRole.aktif(session, auth)).thenReturn(Optional.of("ADMIN"));
        when(svc.importJadual("pengguna")).thenReturn(new PenjanaService.JadualInfo("pengguna",
                List.of(lajur("no_pengenalan", "No Pengenalan"), lajur("emel", "Emel")),
                List.of(), List.of()));

        var res = controller().importJadual("pengguna", auth, session);

        assertEquals("pengguna", res.jadual());
        assertEquals("Pengguna", res.entiti(), "respons mesti membawa nama entiti untuk borang");
        assertEquals(List.of("no_pengenalan", "emel"),
                res.lajur().stream().map(LajurForm::getNama).toList(),
                "respons mesti membawa lajur yang diimport");
    }

    @Test
    void namaEntitiNullApabilaJadualKosong() {
        when(activeRole.aktif(session, auth)).thenReturn(Optional.of("ADMIN"));
        when(svc.importJadual("")).thenReturn(new PenjanaService.JadualInfo("",
                List.of(), List.of(), List.of("Nama jadual tiada")));

        var res = controller().importJadual("", auth, session);

        assertNull(res.entiti(), "jadual kosong tidak sepatutnya menghasilkan entiti");
        assertEquals(List.of("Nama jadual tiada"), res.ralat());
    }
}
