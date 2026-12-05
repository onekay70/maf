package com.example.myapp.generator;

import com.example.myapp.generator.PenjanaService.KolumCfg;
import com.example.myapp.generator.PenjanaService.Konfigurasi;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Templat kod yang dijana. Semua pengganti ditandakan __NAMA__. */
final class JanaKod {
    private JanaKod() {}

    private static final Set<String> NOMBOR = Set.of("Integer", "Long", "Short", "BigDecimal", "Double");

    // ------------------------------------------------------------ pembantu
    private static List<KolumCfg> data(Konfigurasi c) {
        return c.getCols().stream().filter(k -> k.isDisokong() && !k.isPk()).toList();
    }

    private static List<KolumCfg> borang(Konfigurasi c) {
        return data(c).stream().filter(KolumCfg::isBorang).toList();
    }

    private static String pk(Konfigurasi c) {
        return c.getCols().stream().filter(KolumCfg::isPk).map(KolumCfg::getJenisJava).findFirst().orElse("Long");
    }

    private static String cap(String s) { return Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    private static String gt(KolumCfg k) { return "get" + cap(k.getMedan()); }

    private static String st(KolumCfg k) { return "set" + cap(k.getMedan()); }

    private static String ganti(String t, Konfigurasi c) {
        return t.replace("__PAKEJ__", c.getPakej())
                .replace("__E__", c.getEntiti())
                .replace("__PATH__", c.getLaluan())
                .replace("__JADUAL__", c.getJadual())
                .replace("__LABEL__", c.getLabelMenu())
                .replace("__PK__", pk(c));
    }

    // ------------------------------------------------------------ entiti
    static String entiti(Konfigurasi c) {
        StringBuilder f = new StringBuilder();
        StringBuilder m = new StringBuilder();
        for (KolumCfg k : data(c)) {
            StringBuilder col = new StringBuilder("name = \"" + k.getNama() + "\"");
            if (!k.isNullable()) col.append(", nullable = false");
            if ("String".equals(k.getJenisJava())) {
                if ("text".equals(k.getJenisSql())) col.append(", columnDefinition = \"text\"");
                else if (k.getSaiz() > 0 && k.getSaiz() < 100000) col.append(", length = ").append(k.getSaiz());
            }
            f.append("    @Column(").append(col).append(")\n")
                    .append("    private ").append(k.getJenisJava()).append(' ').append(k.getMedan()).append(";\n\n");
            m.append("    public ").append(k.getJenisJava()).append(' ').append(gt(k)).append("() { return ").append(k.getMedan()).append("; }\n")
                    .append("    public void ").append(st(k)).append('(').append(k.getJenisJava()).append(" v) { this.").append(k.getMedan()).append(" = v; }\n");
        }
        String t = """
package __PAKEJ__.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "__JADUAL__")
public class __E__ __EXT__{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private __PK__ id;

__FIELDS__    public __PK__ getId() { return id; }
    public void setId(__PK__ id) { this.id = id; }
__METHODS__}
""";
        return ganti(t.replace("__EXT__", c.isAuditable() ? "extends Auditable " : "")
                .replace("__FIELDS__", f.toString()).replace("__METHODS__", m.toString()), c);
    }

    // ------------------------------------------------------------ repo
    static String repo(Konfigurasi c) {
        String conds = data(c).stream().filter(KolumCfg::isCarian).map(k ->
                "String".equals(k.getJenisJava())
                        ? "lower(e." + k.getMedan() + ") like lower(concat('%', :q, '%'))"
                        : "lower(cast(e." + k.getMedan() + " as string)) like lower(concat('%', :q, '%'))")
                .collect(Collectors.joining(" or "));
        String t;
        if (conds.isEmpty()) {
            t = """
package __PAKEJ__.repo;

import __PAKEJ__.domain.__E__;
import org.springframework.data.jpa.repository.JpaRepository;

public interface __E__Repository extends JpaRepository<__E__, __PK__> {
}
""";
        } else {
            t = """
package __PAKEJ__.repo;

import __PAKEJ__.domain.__E__;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface __E__Repository extends JpaRepository<__E__, __PK__> {

    @Query("select e from __E__ e where __CONDS__")
    Page<__E__> cari(@Param("q") String q, Pageable pageable);
}
""".replace("__CONDS__", conds);
        }
        return ganti(t, c);
    }

    // ------------------------------------------------------------ service
    static String service(Konfigurasi c) {
        boolean ada = data(c).stream().anyMatch(KolumCfg::isCarian);
        StringBuilder set = new StringBuilder();
        for (KolumCfg k : borang(c)) {
            set.append("        e.").append(st(k)).append("(f.").append(gt(k)).append("());\n");
        }
        String cari = ada ? "(q == null || q.isBlank()) ? repo.findAll(p) : repo.cari(q, p)" : "repo.findAll(p)";
        String t = """
package __PAKEJ__.service;

import __PAKEJ__.domain.__E__;
import __PAKEJ__.repo.__E__Repository;
import __PAKEJ__.web.__E__Form;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class __E__Service {
    private final __E__Repository repo;

    public __E__Service(__E__Repository repo) { this.repo = repo; }

    @Transactional(readOnly = true)
    public Page<__E__> cari(String q, Pageable p) {
        return __CARI__;
    }

    @Transactional(readOnly = true)
    public __E__ get(__PK__ id) {
        return repo.findById(id).orElseThrow(() -> new IllegalArgumentException("__E__ tidak wujud: " + id));
    }

    public __E__ simpan(__E__Form f) {
        __E__ e = f.getId() == null ? new __E__() : get(f.getId());
__SET__        return repo.save(e);
    }

    public void padam(__PK__ id) {
        repo.deleteById(id);
        repo.flush();
    }
}
""".replace("__CARI__", cari).replace("__SET__", set.toString());
        return ganti(t, c);
    }

    // ------------------------------------------------------------ form
    static String form(Konfigurasi c) {
        StringBuilder f = new StringBuilder();
        StringBuilder m = new StringBuilder();
        for (KolumCfg k : borang(c)) {
            boolean teks = "String".equals(k.getJenisJava());
            if (k.isWajib()) {
                f.append("    @").append(teks ? "NotBlank" : "NotNull").append("(message = \"").append(k.getLabel()).append(" wajib\")\n");
            }
            if (teks && k.getSaiz() > 0 && k.getSaiz() < 10000 && !"text".equals(k.getJenisSql())) {
                f.append("    @Size(max = ").append(k.getSaiz()).append(", message = \"Maksimum ").append(k.getSaiz()).append(" aksara\")\n");
            }
            if ("LocalDate".equals(k.getJenisJava())) f.append("    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)\n");
            if ("LocalDateTime".equals(k.getJenisJava())) f.append("    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)\n");
            f.append("    private ").append(k.getJenisJava()).append(' ').append(k.getMedan())
                    .append("Boolean".equals(k.getJenisJava()) ? " = Boolean.FALSE" : "").append(";\n\n");
            m.append("    public ").append(k.getJenisJava()).append(' ').append(gt(k)).append("() { return ").append(k.getMedan()).append("; }\n")
                    .append("    public void ").append(st(k)).append('(').append(k.getJenisJava()).append(" v) { this.").append(k.getMedan()).append(" = v; }\n");
        }
        String t = """
package __PAKEJ__.web;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class __E__Form {
    private __PK__ id;

__FIELDS__    public __PK__ getId() { return id; }
    public void setId(__PK__ id) { this.id = id; }
__METHODS__}
""";
        return ganti(t.replace("__FIELDS__", f.toString()).replace("__METHODS__", m.toString()), c);
    }

    // ------------------------------------------------------------ controller
    static String controller(Konfigurasi c) {
        StringBuilder salin = new StringBuilder();
        for (KolumCfg k : borang(c)) {
            salin.append("        f.").append(st(k)).append("(e.").append(gt(k)).append("());\n");
        }
        String t = """
package __PAKEJ__.web;

import __PAKEJ__.domain.__E__;
import __PAKEJ__.service.__E__Service;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/__PATH__")
public class __E__Controller {
    private static final String BASE = "/admin/__PATH__";
    private final __E__Service service;

    public __E__Controller(__E__Service service) { this.service = service; }

    @ModelAttribute("base")
    String base() { return BASE; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        m.addAttribute("page", service.cari(q, PageRequest.of(Math.max(page, 0), 10, Sort.by("id"))));
        m.addAttribute("q", q);
        return "__PATH__/list";
    }

    @GetMapping("/new")
    public String create(Model m) {
        m.addAttribute("form", new __E__Form());
        return "__PATH__/form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable __PK__ id, Model m) {
        __E__ e = service.get(id);
        __E__Form f = new __E__Form();
        f.setId(e.getId());
__SALIN__        m.addAttribute("form", f);
        return "__PATH__/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") __E__Form form, BindingResult br, RedirectAttributes ra) {
        if (br.hasErrors()) return "__PATH__/form";
        service.simpan(form);
        ra.addFlashAttribute("msg", "__LABEL__ berjaya disimpan.");
        return "redirect:" + BASE;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable __PK__ id, RedirectAttributes ra) {
        try {
            service.padam(id);
            ra.addFlashAttribute("msg", "Rekod dipadam.");
        } catch (DataIntegrityViolationException ex) {
            ra.addFlashAttribute("err", "Rekod tidak boleh dipadam kerana masih digunakan.");
        }
        return "redirect:" + BASE;
    }
}
""".replace("__SALIN__", salin.toString());
        return ganti(t, c);
    }

    // ------------------------------------------------------------ templat HTML
    static String senaraiHtml(Konfigurasi c) {
        StringBuilder th = new StringBuilder();
        StringBuilder td = new StringBuilder();
        int n = 0;
        for (KolumCfg k : c.getCols()) {
            if (!k.isDisokong() || !k.isSenarai()) continue;
            n++;
            String ex = "e." + (k.isPk() ? "id" : k.getMedan());
            th.append("<th>").append(k.isPk() ? "ID" : k.getLabel()).append("</th>");
            switch (k.getJenisJava()) {
                case "Boolean" -> td.append("            <td><span class=\"badge\" th:classappend=\"${").append(ex)
                        .append("} ? 'text-bg-success' : 'text-bg-secondary'\" th:text=\"${").append(ex)
                        .append("} ? 'Ya' : 'Tidak'\"></span></td>\n");
                case "LocalDate" -> td.append("            <td th:text=\"${#temporals.format(").append(ex).append(", 'dd/MM/yyyy')}\"></td>\n");
                case "LocalDateTime" -> td.append("            <td th:text=\"${#temporals.format(").append(ex).append(", 'dd/MM/yyyy HH:mm')}\"></td>\n");
                default -> td.append("            <td th:text=\"${").append(ex).append("}\"></td>\n");
            }
        }
        String auditHead = c.isAuditable() ? "<th:block th:replace=\"~{fragments/common :: auditHead}\"></th:block>" : "";
        String auditCells = c.isAuditable() ? "            <th:block th:replace=\"~{fragments/common :: auditCells(${e})}\"></th:block>\n" : "";
        int ncol = n + (c.isAuditable() ? 4 : 0) + 1;
        String t = """
<!DOCTYPE html>
<html th:replace="~{layout/main :: layout(~{::title}, ~{::section})}" xmlns:th="http://www.thymeleaf.org">
<head><title>__LABEL__</title></head>
<body>
<section>
  <div class="d-flex justify-content-between align-items-center mb-3">
    <h3 class="mb-0">__LABEL__</h3>
    <a th:href="@{${base} + '/new'}" class="btn btn-primary"><i class="bi bi-plus-lg"></i> Tambah</a>
  </div>
  <div class="card">
    <div class="card-header"><div th:replace="~{fragments/common :: search(${base}, ${q})}"></div></div>
    <div class="card-body p-0 table-responsive">
      <table class="table table-striped table-hover table-sm mb-0 align-middle">
        <thead><tr>__TH____AUDITHEAD__<th></th></tr></thead>
        <tbody>
          <tr th:each="e : ${page.content}">
__TD____AUDITCELLS__            <td th:replace="~{fragments/common :: actions(${base}, ${e.id})}"></td>
          </tr>
          <tr th:if="${page.empty}"><td colspan="__NCOL__" class="text-center text-muted py-4">Tiada rekod.</td></tr>
        </tbody>
      </table>
    </div>
    <div class="card-footer"><div th:replace="~{fragments/common :: pager(${page}, ${base}, ${q})}"></div></div>
  </div>
</section>
</body>
</html>
""".replace("__TH__", th.toString()).replace("__AUDITHEAD__", auditHead)
                .replace("__TD__", td.toString()).replace("__AUDITCELLS__", auditCells)
                .replace("__NCOL__", String.valueOf(ncol));
        return ganti(t, c);
    }

    static String borangHtml(Konfigurasi c) {
        StringBuilder f = new StringBuilder();
        for (KolumCfg k : borang(c)) {
            String n = k.getMedan();
            String jenis = k.getJenisBorang() == null ? "text" : k.getJenisBorang();
            if ("check".equals(jenis)) {
                f.append("        <div class=\"form-check mb-3\">\n")
                        .append("          <input type=\"checkbox\" th:field=\"*{").append(n).append("}\" class=\"form-check-input\">\n")
                        .append("          <label class=\"form-check-label\" th:for=\"${#ids.prev('").append(n).append("')}\">").append(k.getLabel()).append("</label>\n")
                        .append("        </div>\n");
                continue;
            }
            String input;
            if ("textarea".equals(jenis)) {
                input = "<textarea th:field=\"*{" + n + "}\" rows=\"5\" class=\"form-control\" th:errorclass=\"is-invalid\"></textarea>";
            } else {
                String step = "number".equals(jenis) && ("BigDecimal".equals(k.getJenisJava()) || "Double".equals(k.getJenisJava())) ? " step=\"any\"" : "";
                input = "<input type=\"" + jenis + "\" th:field=\"*{" + n + "}\"" + step + " class=\"form-control\" th:errorclass=\"is-invalid\">";
            }
            f.append("        <div class=\"mb-3\">\n")
                    .append("          <label class=\"form-label\">").append(k.getLabel()).append(k.isWajib() ? " <span class=\"text-danger\">*</span>" : "").append("</label>\n")
                    .append("          ").append(input).append("\n")
                    .append("          <div class=\"invalid-feedback\" th:errors=\"*{").append(n).append("}\"></div>\n")
                    .append("        </div>\n");
        }
        String t = """
<!DOCTYPE html>
<html th:replace="~{layout/main :: layout(~{::title}, ~{::section})}" xmlns:th="http://www.thymeleaf.org">
<head><title th:text="${form.id == null} ? 'Tambah __LABEL__' : 'Edit __LABEL__'">Borang</title></head>
<body>
<section>
  <h3 class="mb-3" th:text="${form.id == null} ? 'Tambah __LABEL__' : 'Edit __LABEL__'">Borang</h3>
  <div class="card">
    <form th:action="@{${base}}" th:object="${form}" method="post" novalidate>
      <div class="card-body">
        <input type="hidden" th:field="*{id}">
__FIELDS__      </div>
      <div class="card-footer">
        <button type="submit" class="btn btn-primary">Simpan</button>
        <a th:href="@{${base}}" class="btn btn-secondary">Batal</a>
      </div>
    </form>
  </div>
</section>
</body>
</html>
""".replace("__FIELDS__", f.toString());
        return ganti(t, c);
    }

    // ------------------------------------------------------------ SQL & nota
    static String menuSql(Konfigurasi c) {
        String kod = c.getLaluan().toUpperCase().replace('-', '_');
        String t = """
-- Daftarkan skrin __LABEL__ dalam menu (di bawah Pentadbiran) dan beri capaian kepada ADMIN.
-- Tukar nama fail ini kepada versi Flyway seterusnya (cth V8__menu___PATH__.sql) sebelum dijalankan.
INSERT INTO modul (kod, keterangan, susunan, id_modul, url, ikon, id_daftar, tarikh_daftar)
SELECT '__KOD__', '__LABEL__', 99, p.id, '/admin/__PATH__', 'bi bi-table', 'SYSTEM', now()
FROM modul p WHERE p.kod = 'PENTADBIRAN';

INSERT INTO capaian_modul (id_modul, id_peranan, id_daftar, tarikh_daftar)
SELECT m.id, r.id, 'SYSTEM', now()
FROM modul m CROSS JOIN peranan r
WHERE r.kod = 'ADMIN' AND m.kod = '__KOD__';
""".replace("__KOD__", kod);
        return ganti(t, c);
    }

    static String bacaSaya(Konfigurasi c) {
        String t = """
KOD CRUD DIJANA untuk jadual "__JADUAL__"  ->  skrin "__LABEL__"

Langkah:
1. Salin semua fail dalam folder src/ ke dalam projek (kekalkan struktur folder).
2. Tukar nama db/migration/V999__menu_*.sql kepada nombor versi Flyway seterusnya (lebih besar daripada migrasi terkini).
   Jadual TIDAK dicipta oleh fail ini; ia dijangka sudah wujud.
3. Mulakan semula aplikasi (Hibernate akan mengesahkan entiti dengan skema, ddl-auto=validate).
4. Log masuk sebagai ADMIN: menu "__LABEL__" muncul di bawah Pentadbiran. Untuk peranan lain, beri capaian melalui skrin Capaian Modul.

Perhatian:
- Hanya lajur dengan jenis disokong dijana (teks, nombor, tarikh, boolean). Lajur lain (cth uuid, json, bytea) diabaikan; jika ia NOT NULL, simpan akan gagal.
- Kunci asing dijana sebagai nombor biasa (tiada dropdown). Tambah secara manual jika perlu.
- Jika "Auditable" dikesan (4 lajur audit), entiti extends Auditable dan jejak audit berfungsi automatik.
- Semak kod yang dijana sebelum digunakan di production.
""";
        return ganti(t, c);
    }
}
