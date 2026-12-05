package com.example.myapp.service;

import com.example.myapp.domain.Pengguna;
import com.example.myapp.repo.PenggunaPerananRepository;
import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.web.EmelHantarForm;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

/** Hantar emel daripada skrin admin: kumpul penerima, gantikan {{pemegang tempat}}, hantar, rekod. */
@Service
public class EmelPukalService {
    public static final int MAKS_PENERIMA = 200;
    private static final Pattern EMEL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public record Hasil(int berjaya, int gagal, int dilangkau, int jumlah) {}

    private final EmelService emel;
    private final PenggunaRepository penggunaRepo;
    private final PenggunaPerananRepository ppRepo;

    public EmelPukalService(EmelService emel, PenggunaRepository penggunaRepo, PenggunaPerananRepository ppRepo) {
        this.emel = emel;
        this.penggunaRepo = penggunaRepo;
        this.ppRepo = ppRepo;
    }

    public Set<String> kumpulPenerima(EmelHantarForm f) {
        Set<String> out = new LinkedHashSet<>();
        if (f.getPenerima() != null) {
            for (String t : f.getPenerima().split("[,;\\s]+")) {
                String e = t.trim().toLowerCase();
                if (EMEL.matcher(e).matches()) out.add(e);
            }
        }
        String k = f.getKumpulan();
        if ("SEMUA".equals(k)) {
            penggunaRepo.findAll().stream().filter(Pengguna::isAktif).forEach(p -> tambah(out, p));
        } else if (k != null && !k.isBlank()) {
            ppRepo.findByPerananKod(k).forEach(pp -> {
                if (pp.getPengguna().isAktif()) tambah(out, pp.getPengguna());
            });
        }
        return out;
    }

    private void tambah(Set<String> out, Pengguna p) {
        if (p.getEmel() != null && EMEL.matcher(p.getEmel().trim()).matches()) out.add(p.getEmel().trim().toLowerCase());
    }

    public Hasil hantar(EmelHantarForm f, Set<String> penerima, String oleh) {
        int ok = 0, gagal = 0, langkau = 0;
        String hari = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        for (String alamat : penerima) {
            Map<String, String> v = new HashMap<>();
            Optional<Pengguna> p = penggunaRepo.findFirstByEmelIgnoreCase(alamat);
            v.put("nama", p.map(Pengguna::getNama).orElse("Pengguna"));
            v.put("noPengenalan", p.map(Pengguna::getNoPengenalan).orElse(""));
            v.put("emel", alamat);
            v.put("tarikh", hari);

            String subjek = isi(f.getSubjek(), v, false).replaceAll("[\\r\\n]+", " ").trim();
            String badan = f.isHtml()
                    ? isi(f.getKandungan(), v, true)
                    : HtmlUtils.htmlEscape(isi(f.getKandungan(), v, false)).replace("\r\n", "\n").replace("\n", "<br>");

            String status = emel.hantarBebas(alamat, subjek, badan, oleh);
            switch (status) {
                case EmelService.BERJAYA -> ok++;
                case EmelService.DILANGKAU -> langkau++;
                default -> gagal++;
            }
        }
        return new Hasil(ok, gagal, langkau, penerima.size());
    }

    private String isi(String teks, Map<String, String> v, boolean escape) {
        String r = teks;
        for (Map.Entry<String, String> e : v.entrySet()) {
            r = r.replace("{{" + e.getKey() + "}}", escape ? HtmlUtils.htmlEscape(e.getValue()) : e.getValue());
        }
        return r;
    }
}
