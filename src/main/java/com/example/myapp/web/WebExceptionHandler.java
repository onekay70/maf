package com.example.myapp.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.io.IOException;

/** Global (tanpa penapis pakej) kerana ralat saiz fail berlaku sebelum pengendali dipilih. */
@ControllerAdvice
public class WebExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView failTerlaluBesar(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String uri = req.getRequestURI().substring(req.getContextPath().length());
        if (uri.startsWith("/api/")) {
            res.setStatus(413);
            res.setContentType("application/problem+json");
            res.getWriter().write("{\"status\":413,\"detail\":\"Fail terlalu besar. Maksimum 5MB.\"}");
            return new ModelAndView();
        }
        FlashMap fm = RequestContextUtils.getOutputFlashMap(req);
        fm.put("err", "Fail terlalu besar. Saiz maksimum ialah 5MB.");
        String sasaran = uri.startsWith("/admin/katalog") ? "/admin/katalog"
                : uri.startsWith("/admin/post") ? "/admin/post" : "/";
        return new ModelAndView("redirect:" + sasaran);
    }
}
