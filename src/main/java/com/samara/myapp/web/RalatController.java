package com.samara.myapp.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

/** Halaman ralat gaya MyApp untuk 403, 404 dan 500. */
@Controller
public class RalatController implements ErrorController {

    @RequestMapping("/error")
    public String ralat(HttpServletRequest req, Model model) {
        Object kodObj = req.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = kodObj instanceof Number n ? n.intValue() : 500;
        String tajuk;
        String mesej;
        if (status == HttpStatus.NOT_FOUND.value()) {
            tajuk = "Halaman tidak dijumpai";
            mesej = "Pautan ini tidak wujud atau telah dipindahkan. Semak semula alamat, atau kembali ke halaman utama.";
        } else if (status == HttpStatus.FORBIDDEN.value()) {
            tajuk = "Akses tidak dibenarkan";
            mesej = "Anda tidak mempunyai capaian untuk halaman ini. Hubungi pentadbir jika anda rasa ini ialah kesilapan.";
        } else if (status == HttpStatus.METHOD_NOT_ALLOWED.value()) {
            tajuk = "Kaedah tidak dibenarkan";
            mesej = "Tindakan ini tidak disokong untuk halaman ini.";
        } else {
            status = HttpStatus.INTERNAL_SERVER_ERROR.value();
            tajuk = "Ada masalah pada pelayan";
            mesej = "Sistem menghadapi ralat yang tidak dijangka. Sila cuba semula sebentar lagi. Jika masalah berterusan, hubungi pentadbir.";
        }
        model.addAttribute("status", status);
        model.addAttribute("tajuk", tajuk);
        model.addAttribute("mesej", mesej);
        return "error/ralat";
    }
}
