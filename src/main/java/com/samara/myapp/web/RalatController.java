package com.samara.myapp.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

import java.net.URI;

/** Halaman ralat gaya MyApp untuk 403, 404 dan 500. Laluan /api/** pulangkan JSON problem+json. */
@Controller
public class RalatController implements ErrorController {

    @RequestMapping("/error")
    public Object ralat(HttpServletRequest req) {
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
        } else if (status >= 500) {
            status = HttpStatus.INTERNAL_SERVER_ERROR.value();
            tajuk = "Ada masalah pada pelayan";
            mesej = "Sistem menghadapi ralat yang tidak dijangka. Sila cuba semula sebentar lagi. Jika masalah berterusan, hubungi pentadbir.";
        } else {
            tajuk = "Permintaan tidak dapat diproses";
            mesej = "Permintaan ini tidak sah atau tidak dapat diproses. Semak semula dan cuba lagi.";
        }

        Object uriObj = req.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        String uri = uriObj instanceof String s ? s : req.getRequestURI();
        String konteks = req.getContextPath() == null ? "" : req.getContextPath();
        String laluan = uri != null && uri.startsWith(konteks) ? uri.substring(konteks.length()) : uri;

        if (laluan != null && laluan.startsWith("/api/")) {
            ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.valueOf(status), mesej);
            p.setTitle(tajuk);
            p.setType(URI.create("about:blank"));
            p.setProperty("path", laluan);
            return ResponseEntity.status(status)
                    .contentType(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON)
                    .body(p);
        }
        ModelAndView mv = new ModelAndView("error/ralat");
        mv.addObject("status", status);
        mv.addObject("tajuk", tajuk);
        mv.addObject("mesej", mesej);
        return mv;
    }
}
