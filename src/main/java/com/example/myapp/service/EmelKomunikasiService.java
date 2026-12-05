package com.example.myapp.service;

import com.example.myapp.audit.AuditTrailService;
import com.example.myapp.audit.Pelaku;
import com.example.myapp.domain.Pengguna;
import com.example.myapp.repo.PenggunaPerananRepository;
import com.example.myapp.repo.PenggunaRepository;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Hantar emel daripada sistem (templat boleh diurus). Setiap emel direkod dalam log_emel (jenis KOMUNIKASI). */
@Service
public class EmelKomunikasiService {
    private static final Logger log = LoggerFactory.getLogger(EmelKomunikasiService.class);
    private static final Pattern PEMEGANG = Pattern.compile("\\{\\{\\s*([A-Za-z0-9_]+)\\s*}}");
    private static final Pattern EMEL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final DateTimeFormatter TARIKH =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ms-MY"));

    public static final List<String> PEMEGANG_TEMPAT = List.of("nama", "noPengenalan", "emel", "tarikh");

    /** Bentuk paparan, cth. {{nama}} (disediakan di sini supaya templat Thymeleaf tidak perlu menulis kurungan berganda). */
    public static List<String> pemegangPaparan() {
        return PEMEGANG_TEMPAT.stream().map(p -> "{{" + p + "}}").toList();
    }

    public record Penerima(String emel, String nama, String noPengenalan) {}
    public record Kumpulan(List<Penerima> penerima, List<String> tidakSah) {}
    public record Ringkasan(int jumlah, int berjaya, int gagal, int dilangkau, List<String> ralat) {}
    public record Pratonton(String subjek, String html) {}

    private final PenggunaRepository penggunaRepo;
    private final PenggunaPerananRepository ppRepo;
    private final ObjectProvider<JavaMailSender> senderProvider;
    private final LogEmelService logEmel;
    private final AuditTrailService audit;

    @Value("${app.mail.enabled:true}") private boolean enabled;
    @Value("${app.mail.from:noreply@myapp.local}") private String from;
    @Value("${app.mail.had-penerima:100}") private int had;

    public EmelKomunikasiService(PenggunaRepository penggunaRepo, PenggunaPerananRepository ppRepo,
                                 ObjectProvider<JavaMailSender> senderProvider, LogEmelService logEmel,
                                 AuditTrailService audit) {
        this.penggunaRepo = penggunaRepo;
        this.ppRepo = ppRepo;
        this.senderProvider = senderProvider;
        this.logEmel = logEmel;
        this.audit = audit;
    }

    public int hadPenerima() { return had; }

    // ------------------------------------------------------------ pemegang tempat & paparan
    private Map<String, String> data(Penerima p) {
        Map<String, String> m = new HashMap<>();
        m.put("nama", p.nama() == null || p.nama().isBlank() ? "Tuan/Puan" : p.nama());
        m.put("noPengenalan", p.noPengenalan() == null ? "" : p.noPengenalan());
        m.put("emel", p.emel() == null ? "" : p.emel());
        m.put("tarikh", LocalDate.now().format(TARIKH));
        return m;
    }

    /** Ganti {{pemegang}}; pemegang tidak dikenali dibiarkan seperti asal. */
    private String ganti(String teks, Map<String, String> data, boolean escapeNilai) {
        if (teks == null) return "";
        Matcher m = PEMEGANG.matcher(teks);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String nilai = data.get(m.group(1));
            String ganti = nilai == null ? m.group() : (escapeNilai ? HtmlUtils.htmlEscape(nilai) : nilai);
            m.appendReplacement(sb, Matcher.quoteReplacement(ganti));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public String subjekRender(String subjek, Penerima p) {
        String s = ganti(subjek, data(p), false).replaceAll("[\\r\\n]+", " ").trim();
        return s.length() > 200 ? s.substring(0, 200) : s;
    }

    public String htmlRender(String kandungan, String format, Penerima p) {
        String body;
        if ("HTML".equalsIgnoreCase(format)) {
            body = ganti(kandungan, data(p), true);          // HTML penulis dipercayai; nilai pemegang di-escape
        } else {
            String teks = ganti(kandungan, data(p), false).replace("\r\n", "\n");
            body = HtmlUtils.htmlEscape(teks).replace("\n", "<br>");
        }
        return bungkus(body);
    }

    public Pratonton pratonton(String subjek, String kandungan, String format) {
        Penerima sampel = new Penerima("contoh@emel.com", "Nama Contoh", "900101015555");
        return new Pratonton(subjekRender(subjek, sampel), htmlRender(kandungan, format, sampel));
    }

    private String bungkus(String body) {
        return """
                <!DOCTYPE html><html><head><meta charset="UTF-8"></head>
                <body style="margin:0;padding:24px;background:#f4f6f9;font-family:Arial,Helvetica,sans-serif;color:#212529;">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0"><tr><td align="center">
                <table role="presentation" width="560" cellpadding="0" cellspacing="0" style="background:#ffffff;border-radius:8px;overflow:hidden;">
                <tr><td style="background:#0d6efd;color:#ffffff;padding:18px 24px;font-size:20px;font-weight:bold;">MyApp</td></tr>
                <tr><td style="padding:24px;line-height:1.6;">%s</td></tr>
                <tr><td style="padding:16px 24px;font-size:12px;color:#6c757d;background:#f8f9fa;">Emel ini dihantar oleh sistem MyApp.</td></tr>
                </table></td></tr></table></body></html>
                """.formatted(body);
    }

    // ------------------------------------------------------------ penerima
    public Kumpulan kumpul(List<Long> idPengguna, Long idPeranan, String alamatLain) {
        Map<String, Penerima> peta = new LinkedHashMap<>();
        List<String> tidakSah = new ArrayList<>();

        if (idPengguna != null && !idPengguna.isEmpty()) {
            for (Pengguna p : penggunaRepo.findAllById(idPengguna)) tambah(peta, p);
        }
        if (idPeranan != null) {
            for (Pengguna p : ppRepo.penggunaAktifByPeranan(idPeranan)) tambah(peta, p);
        }
        if (alamatLain != null && !alamatLain.isBlank()) {
            for (String t : alamatLain.split("[,;\\s]+")) {
                if (t.isBlank()) continue;
                if (t.length() <= 150 && EMEL.matcher(t).matches()) {
                    peta.putIfAbsent(t.toLowerCase(), new Penerima(t, null, null));
                } else {
                    tidakSah.add(t);
                }
            }
        }
        return new Kumpulan(new ArrayList<>(peta.values()), tidakSah);
    }

    private void tambah(Map<String, Penerima> peta, Pengguna p) {
        if (!p.isAktif() || p.getEmel() == null || !EMEL.matcher(p.getEmel()).matches()) return;
        peta.putIfAbsent(p.getEmel().toLowerCase(), new Penerima(p.getEmel(), p.getNama(), p.getNoPengenalan()));
    }

    // ------------------------------------------------------------ hantar
    public Ringkasan hantar(List<Penerima> senarai, String subjek, String kandungan, String format, String kodTemplat) {
        if (senarai.isEmpty()) throw new IllegalArgumentException("Tiada penerima");
        if (senarai.size() > had) {
            throw new IllegalArgumentException("Bilangan penerima (" + senarai.size() + ") melebihi had " + had + " sekali hantar");
        }
        String oleh = Pelaku.semasa();
        int berjaya = 0, gagal = 0, dilangkau = 0;
        List<String> ralat = new ArrayList<>();
        JavaMailSender sender = senderProvider.getIfAvailable();

        for (Penerima p : senarai) {
            String subj = subjekRender(subjek, p);
            if (!enabled) {
                logEmel.catat(p.emel(), subj, "KOMUNIKASI", "DILANGKAU", "app.mail.enabled=false", oleh);
                dilangkau++;
                continue;
            }
            try {
                if (sender == null) throw new IllegalStateException("JavaMailSender tidak dikonfigurasi");
                MimeMessage msg = sender.createMimeMessage();
                MimeMessageHelper h = new MimeMessageHelper(msg, "UTF-8");
                h.setFrom(from);
                h.setTo(p.emel());
                h.setSubject(subj);
                h.setText(htmlRender(kandungan, format, p), true);
                sender.send(msg);
                logEmel.catat(p.emel(), subj, "KOMUNIKASI", "BERJAYA", null, oleh);
                berjaya++;
            } catch (Exception e) {
                gagal++;
                String mesej = e.getClass().getSimpleName() + ": " + e.getMessage();
                if (ralat.size() < 5) ralat.add(p.emel() + " - " + mesej);
                log.warn("Gagal hantar emel komunikasi kepada {}: {}", p.emel(), mesej);
                logEmel.catat(p.emel(), subj, "KOMUNIKASI", "GAGAL", mesej, oleh);
            }
        }
        audit.catat("HANTAR_EMEL", null, null,
                "Penerima: " + senarai.size() + "; berjaya: " + berjaya + ", gagal: " + gagal + ", dilangkau: " + dilangkau
                        + "\nSubjek: " + subjek + (kodTemplat == null || kodTemplat.isBlank() ? "" : "\nTemplat: " + kodTemplat));
        return new Ringkasan(senarai.size(), berjaya, gagal, dilangkau, ralat);
    }
}
