package com.example.myapp.web;

import com.example.myapp.domain.Post;
import com.example.myapp.repo.KatalogRepository;
import com.example.myapp.repo.PostRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;

@Controller
public class PublicController {
    private final KatalogRepository katalogRepo;
    private final PostRepository postRepo;

    public PublicController(KatalogRepository katalogRepo, PostRepository postRepo) {
        this.katalogRepo = katalogRepo;
        this.postRepo = postRepo;
    }

    @GetMapping("/")
    public String home(Model m) {
        m.addAttribute("nav", "home");
        m.addAttribute("katalog", katalogRepo.findTop6ByAktifTrueOrderByTurutanAscIdAsc());
        m.addAttribute("posts", postRepo.findByTerbitTrueOrderByTarikhTerbitDescIdDesc(PageRequest.of(0, 3)).getContent());
        return "public/home";
    }

    @GetMapping("/tentang")
    public String tentang(Model m) {
        m.addAttribute("nav", "tentang");
        return "public/tentang";
    }

    @GetMapping("/katalog")
    public String katalog(@RequestParam(required = false) String kategori, Model m) {
        boolean semua = kategori == null || kategori.isBlank();
        m.addAttribute("nav", "katalog");
        m.addAttribute("items", semua ? katalogRepo.findByAktifTrueOrderByTurutanAscIdAsc()
                : katalogRepo.findByAktifTrueAndKategoriOrderByTurutanAscIdAsc(kategori));
        m.addAttribute("kategoriList", katalogRepo.kategoriAktif());
        m.addAttribute("kategori", semua ? "" : kategori);
        return "public/katalog";
    }

    @GetMapping("/post")
    public String posts(@RequestParam(defaultValue = "0") int page, Model m) {
        Page<Post> p = postRepo.findByTerbitTrueOrderByTarikhTerbitDescIdDesc(PageRequest.of(Math.max(page, 0), 6));
        m.addAttribute("nav", "post");
        m.addAttribute("page", p);
        return "public/post-list";
    }

    @GetMapping("/post/{slug}")
    public String post(@PathVariable String slug, Model m) {
        Post p = postRepo.findBySlugAndTerbitTrue(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post tidak dijumpai"));
        List<String> perenggan = Arrays.stream(p.getKandungan().split("\\R\\s*\\R"))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
        List<Post> lain = postRepo.findByTerbitTrueOrderByTarikhTerbitDescIdDesc(PageRequest.of(0, 4))
                .getContent().stream().filter(x -> !x.getSlug().equals(slug)).limit(3).toList();
        m.addAttribute("nav", "post");
        m.addAttribute("post", p);
        m.addAttribute("perenggan", perenggan);
        m.addAttribute("lain", lain);
        return "public/post-detail";
    }
}
