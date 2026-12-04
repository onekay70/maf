package com.example.myapp.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class CaptchaModelAdvice {
    @Value("${app.captcha.enabled:true}") private boolean enabled;
    @Value("${app.captcha.site-key:}") private String siteKey;

    @ModelAttribute
    public void captcha(Model m) {
        m.addAttribute("captchaOn", enabled);
        m.addAttribute("captchaSiteKey", siteKey);
    }
}
