package com.example.myapp.service;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Pengesahan Cloudflare Turnstile (API serasi dengan reCAPTCHA/hCaptcha: tukar verify-url dan nama parameter). */
@Service
public class CaptchaService {
    private static final Logger log = LoggerFactory.getLogger(CaptchaService.class);
    public static final String PARAM = "cf-turnstile-response";

    @Value("${app.captcha.enabled:true}") private boolean enabled;
    @Value("${app.captcha.secret:}") private String secret;
    @Value("${app.captcha.verify-url:}") private String verifyUrl;

    private final RestClient client;

    public CaptchaService() {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(3000);
        f.setReadTimeout(5000);
        this.client = RestClient.builder().requestFactory(f).build();
    }

    public boolean sahkan(HttpServletRequest req) {
        if (!enabled) return true;
        String token = req.getParameter(PARAM);
        if (token == null || token.isBlank()) return false;
        try {
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("secret", secret);
            body.add("response", token);
            body.add("remoteip", req.getRemoteAddr());
            Map<String, Object> res = client.post().uri(verifyUrl)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(body)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            return res != null && Boolean.TRUE.equals(res.get("success"));
        } catch (Exception e) {
            log.warn("Pengesahan captcha gagal (fail-closed): {}", e.getMessage());
            return false;
        }
    }
}
