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
import org.springframework.web.util.HtmlUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Map;

@Service
public class EmelService {
    private static final Logger log = LoggerFactory.getLogger(EmelService.class);
    public static final String BERJAYA = "BERJAYA";
    public static final String GAGAL = "GAGAL";
    public static final String DILANGKAU = "DILANGKAU";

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

    /** Emel bebas (skrin Hantar Emel). {@code htmlBadan} dibungkus dalam reka letak jenama. */
    public String hantarBebas(String kepada, String subjek, String htmlBadan, String oleh) {
        if (devLog) log.info("[DEV-EMEL] kepada={} subjek={}", kepada, subjek);
        return kirim(kepada, subjek, bungkus(htmlBadan), "MANUAL", oleh);
    }

    private void hantar(Pengguna p, String subjek, String templat, String jenis, Map<String, Object> data) {
        if (devLog) log.info("[DEV-EMEL] kepada={} subjek={} data={}", p.getEmel(), subjek, data);
        String html;
        try {
            Context ctx = new Context();
            ctx.setVariables(data);
            html = engine.process(templat, ctx);
        } catch (Exception e) {
            logEmel.catat(p.getEmel(), subjek, jenis, GAGAL, "Templat: " + e.getMessage(), p.getNoPengenalan());
            return;
        }
        kirim(p.getEmel(), subjek, html, jenis, p.getNoPengenalan());
    }

    private String kirim(String kepada, String subjek, String html, String jenis, String oleh) {
        if (!enabled) {
            logEmel.catat(kepada, subjek, jenis, DILANGKAU, "app.mail.enabled=false", oleh);
            return DILANGKAU;
        }
        try {
            if (kepada == null || kepada.isBlank()) throw new IllegalStateException("Tiada alamat emel");
            JavaMailSender sender = senderProvider.getIfAvailable();
            if (sender == null) throw new IllegalStateException("JavaMailSender tidak dikonfigurasi");

            MimeMessage msg = sender.createMimeMessage();
            MimeMessageHelper h = new MimeMessageHelper(msg, "UTF-8");
            h.setFrom(from);
            h.setTo(kepada);
            h.setSubject(subjek);
            h.setText(html, true);
            sender.send(msg);

            logEmel.catat(kepada, subjek, jenis, BERJAYA, null, oleh);
            return BERJAYA;
        } catch (Exception e) {
            log.warn("Gagal hantar emel {} kepada {}: {}", jenis, kepada, e.getMessage());
            logEmel.catat(kepada, subjek, jenis, GAGAL, e.getClass().getSimpleName() + ": " + e.getMessage(), oleh);
            return GAGAL;
        }
    }

    static String bungkus(String isi) {
        return "<!DOCTYPE html><html><head><meta charset=\"UTF-8\"></head>"
                + "<body style=\"margin:0;padding:24px;background:#f4f6f9;font-family:Arial,Helvetica,sans-serif;color:#212529;\">"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"><tr><td align=\"center\">"
                + "<table role=\"presentation\" width=\"560\" cellpadding=\"0\" cellspacing=\"0\" style=\"background:#ffffff;border-radius:8px;overflow:hidden;\">"
                + "<tr><td style=\"background:#0d6efd;color:#ffffff;padding:18px 24px;font-size:20px;font-weight:bold;\">MyApp</td></tr>"
                + "<tr><td style=\"padding:24px;line-height:1.6;\">" + isi + "</td></tr>"
                + "<tr><td style=\"padding:16px 24px;font-size:12px;color:#6c757d;background:#f8f9fa;\">Emel ini dihantar oleh sistem MyApp.</td></tr>"
                + "</table></td></tr></table></body></html>";
    }

    /** Pembantu untuk kegunaan luar: escape HTML. */
    public static String esc(String s) { return HtmlUtils.htmlEscape(s == null ? "" : s); }
}
