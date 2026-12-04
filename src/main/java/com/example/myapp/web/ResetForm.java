package com.example.myapp.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ResetForm {
    @NotBlank
    private String token;

    @NotBlank(message = "Kata laluan wajib")
    @Size(min = 8, max = 100, message = "Kata laluan sekurang-kurangnya 8 aksara")
    private String kataLaluan;

    @NotBlank(message = "Sila sahkan kata laluan")
    private String sahkanKataLaluan;

    public String getToken() { return token; }
    public void setToken(String v) { this.token = v; }
    public String getKataLaluan() { return kataLaluan; }
    public void setKataLaluan(String v) { this.kataLaluan = v; }
    public String getSahkanKataLaluan() { return sahkanKataLaluan; }
    public void setSahkanKataLaluan(String v) { this.sahkanKataLaluan = v; }
}
