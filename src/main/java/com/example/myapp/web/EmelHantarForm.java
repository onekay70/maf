package com.example.myapp.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class EmelHantarForm {
    private Long templatId;

    @Size(max = 20000, message = "Terlalu panjang")
    private String penerima;

    private String kumpulan = "";

    @NotBlank(message = "Subjek wajib")
    @Size(max = 200, message = "Maksimum 200 aksara")
    private String subjek;

    @NotBlank(message = "Kandungan wajib")
    private String kandungan;

    private boolean html = true;

    public Long getTemplatId() { return templatId; }
    public void setTemplatId(Long v) { this.templatId = v; }
    public String getPenerima() { return penerima; }
    public void setPenerima(String v) { this.penerima = v; }
    public String getKumpulan() { return kumpulan; }
    public void setKumpulan(String v) { this.kumpulan = v; }
    public String getSubjek() { return subjek; }
    public void setSubjek(String v) { this.subjek = v; }
    public String getKandungan() { return kandungan; }
    public void setKandungan(String v) { this.kandungan = v; }
    public boolean isHtml() { return html; }
    public void setHtml(boolean v) { this.html = v; }
}
