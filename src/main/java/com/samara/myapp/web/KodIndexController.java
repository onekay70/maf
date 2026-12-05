package com.samara.myapp.web;

import com.samara.myapp.domain.kod.KodJenis;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** /admin/kod (satu menu) dihalakan ke jenis kod pertama; jenis lain dipilih dalam halaman. */
@Controller
public class KodIndexController {

    @GetMapping("/admin/kod")
    public String jenisDefault() {
        return "redirect:/admin/kod/" + KodJenis.values()[0].getSlug();
    }
}
