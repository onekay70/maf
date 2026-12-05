package com.example.myapp.service;

import com.example.myapp.domain.Pengguna;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Map;

@Service
public class EmelService {
    private static final Logger log = LoggerFactory.getLogger(EmelService.class);

    private final ObjectProvider<JavaMailSender> senderProvider;
    private final TemplateEngine engine;
    private final LogEmelService logEmel;

    @Value("${app.mail.enabled:true}") private boolean enabled;
    @Value("${app.mail.from:noreply@myapp.local}") private String from;
    @Value("${app.mail.dev-log:false}") private boolean devLog;
    @Value("${app.base-url:http://localhost:8080}") private String baseUrl;

    public EmelService(ObjectProvider<JavaMailSender> senderProvider, TemplateEngine engine, LogEmelService logEmel) {
        this.senderProvider = senderProvider;
        this.engine = engine;
        this.logEmel = logEmel;
    }

    public void hantarAktivasi(Pengguna p, String token) {
        hantar(p, "Aktifkan akaun anda", "emel/aktivasi", "AKTIVASI",
                Map.of("nama", p.getNama(), "pautan", baseUrl + "/aktifkan?token=" + token));
    }

    public void hantarReset(Pengguna p, String token) {
        hantar(p, "Tetapkan semula kata laluan", "emel/reset", "RESET",
                Map.of("nama", p.getNama(), "pautan", baseUrl + "/reset-kata-laluan?token=" + token));
    }

    public void hantarOtp(Pengguna p, String otp, int minit) {
        hantar(p, "Kod OTP log masuk anda", "emel/otp", "OTP",
                Map.of("nama", p.getNama(), "otp", otp, "minit", minit));
    }

    private void hantar(Pengguna p, String subjek, String templat, String jenis, Map<String, Object> data) {
        String kepada = p.getEmel();
        String oleh = p.getNoPengenalan();
        if (devLog) {
            log.info("[DEV-EMEL] kepada={} subjek={} data={}", kepada, subjek, data);
        }
        if (!enabled) {
            logEmel.catat(kepada, subjek, jenis, "DILANGKAU", "app.mail.enabled=false", oleh);
            return;
        }
        try {
            if (kepada == null || kepada.isBlank()) throw new IllegalStateException("Pengguna tiada alamat emel");
            JavaMailSender sender = senderProvider.getIfAvailable();
            if (sender == null) throw new IllegalStateException("JavaMailSender tidak dikonfigurasi");

            Context ctx = new Context();
            ctx.setVariables(data);
            String html = engine.process(templat, ctx);

            MimeMessage msg = sender.createMimeMessage();
            MimeMessageHelper h = new MimeMessageHelper(msg, "UTF-8");
            h.setFrom(from);
            h.setTo(kepada);
            h.setSubject(subjek);
            h.setText(html, true);
            sender.send(msg);

            logEmel.catat(kepada, subjek, jenis, "BERJAYA", null, oleh);
        } catch (Exception e) {
            log.warn("Gagal hantar emel {} kepada {}: {}", jenis, kepada, e.getMessage());
            logEmel.catat(kepada, subjek, jenis, "GAGAL", e.getClass().getSimpleName() + ": " + e.getMessage(), oleh);
        }
    }
}
