package com.example.myapp.web;

import com.example.myapp.repo.JejakAuditRepository;
import com.example.myapp.repo.LogEmelRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin")
public class LogAdminController {
    private final JejakAuditRepository auditRepo;
    private final LogEmelRepository emelRepo;

    public LogAdminController(JejakAuditRepository auditRepo, LogEmelRepository emelRepo) {
        this.auditRepo = auditRepo;
        this.emelRepo = emelRepo;
    }

    private Pageable pg(int page) {
        return PageRequest.of(Math.max(page, 0), 20, Sort.by(Sort.Direction.DESC, "id"));
    }

    @GetMapping("/jejak-audit")
    public String audit(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        var p = PageUtil.blank(q) ? auditRepo.findAll(pg(page))
                : auditRepo.findByPenggunaContainingIgnoreCaseOrEntitiContainingIgnoreCaseOrTindakanContainingIgnoreCase(
                        q, q, q, pg(page));
        m.addAttribute("page", p);
        m.addAttribute("q", q);
        m.addAttribute("base", "/admin/jejak-audit");
        return "jejak-audit/list";
    }

    @GetMapping("/log-emel")
    public String emel(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        var p = PageUtil.blank(q) ? emelRepo.findAll(pg(page))
                : emelRepo.findByKepadaContainingIgnoreCaseOrSubjekContainingIgnoreCaseOrJenisContainingIgnoreCase(
                        q, q, q, pg(page));
        m.addAttribute("page", p);
        m.addAttribute("q", q);
        m.addAttribute("base", "/admin/log-emel");
        return "log-emel/list";
    }
}
