package com.example.myapp.web;

import com.example.myapp.domain.Post;
import com.example.myapp.repo.PostRepository;
import com.example.myapp.service.ImejService;
import com.example.myapp.service.SlugUtil;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/admin/post")
public class PostAdminController {
    private static final String BASE = "/admin/post";
    private final PostRepository repo;
    private final ImejService imej;

    public PostAdminController(PostRepository repo, ImejService imej) {
        this.repo = repo;
        this.imej = imej;
    }

    @ModelAttribute("base")
    String base() { return BASE; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        var p = PageUtil.blank(q) ? repo.findAll(PageUtil.of(page))
                : repo.findByTajukContainingIgnoreCaseOrPenulisContainingIgnoreCase(q, q, PageUtil.of(page));
        m.addAttribute("page", p);
        m.addAttribute("q", q);
        return "post/list";
    }

    @GetMapping("/new")
    public String create(Authentication auth, Model m) {
        PostForm f = new PostForm();
        f.setPenulis(auth.getName());
        f.setTarikhTerbit(LocalDate.now());
        m.addAttribute("form", f);
        return "post/form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model m) {
        Post e = repo.findById(id).orElseThrow();
        PostForm f = new PostForm();
        f.setId(e.getId());
        f.setTajuk(e.getTajuk());
        f.setSlug(e.getSlug());
        f.setRingkasan(e.getRingkasan());
        f.setKandungan(e.getKandungan());
        f.setImejUrl(e.getImejUrl());
        f.setPenulis(e.getPenulis());
        f.setTarikhTerbit(e.getTarikhTerbit());
        f.setTerbit(e.isTerbit());
        m.addAttribute("form", f);
        return "post/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") PostForm form, BindingResult br,
                       @RequestParam(value = "imej", required = false) MultipartFile fail,
                       Authentication auth, RedirectAttributes ra) {
        if (br.hasErrors()) return "post/form";

        String imejBaru = null;
        if (fail != null && !fail.isEmpty()) {
            try {
                imejBaru = imej.simpan(fail);
            } catch (IllegalArgumentException ex) {
                br.reject("imej", ex.getMessage());
                return "post/form";
            }
        }

        Post e = form.getId() == null ? new Post() : repo.findById(form.getId()).orElseThrow();
        String lama = e.getImejUrl();
        String asas = SlugUtil.slugify(PageUtil.blank(form.getSlug()) ? form.getTajuk() : form.getSlug());
        Long idSemasa = e.getId();
        e.setSlug(SlugUtil.unik(asas, s -> repo.findBySlug(s).filter(x -> !x.getId().equals(idSemasa)).isPresent()));
        e.setTajuk(form.getTajuk().trim());
        e.setRingkasan(PageUtil.blank(form.getRingkasan()) ? null : form.getRingkasan().trim());
        e.setKandungan(form.getKandungan());
        e.setPenulis(PageUtil.blank(form.getPenulis()) ? auth.getName() : form.getPenulis().trim());
        e.setTarikhTerbit(form.getTarikhTerbit() == null ? LocalDate.now() : form.getTarikhTerbit());
        e.setTerbit(form.isTerbit());

        if (imejBaru != null) e.setImejUrl(imejBaru);
        else if (form.isBuangImej()) e.setImejUrl(null);
        else e.setImejUrl(PageUtil.blank(form.getImejUrl()) ? null : form.getImejUrl().trim());

        repo.save(e);
        if (lama != null && !lama.equals(e.getImejUrl())) imej.padam(lama);
        ra.addFlashAttribute("msg", "Post berjaya disimpan.");
        return "redirect:" + BASE;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        Post e = repo.findById(id).orElseThrow();
        String url = e.getImejUrl();
        repo.delete(e);
        imej.padam(url);
        ra.addFlashAttribute("msg", "Post dipadam.");
        return "redirect:" + BASE;
    }
}
