package com.example.myapp.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ApiDocsController {

    /** Swagger UI dibenamkan dalam layout AdminLTE. Dilindungi oleh /admin/** (ADMIN). */
    @GetMapping("/admin/api-docs")
    public String apiDocs() { return "admin/api-docs"; }
}
