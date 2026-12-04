package com.example.myapp.web;

import jakarta.validation.constraints.*;

public class RegisterForm {
    @NotBlank(message = "No. pengenalan wajib")
    @Size(max = 30, message = "Maksimum 30 aksara")
    private String noPengenalan;

    @NotBlank(message = "Emel wajib")
    @Email(message = "Format emel tidak sah")
    private String emel;

    @NotBlank(message = "Nama wajib")
    @Size(max = 150)
    private String nama;

    @Pattern(regexp = "^$|^[0-9+\\- ]{7,20}$", message = "No. telefon tidak sah")
    private String noTelefon;

    @NotBlank(message = "Kata laluan wajib")
    @Size(min = 8, max = 100, message = "Kata laluan sekurang-kurangnya 8 aksara")
    private String kataLaluan;

    @NotBlank(message = "Sila sahkan kata laluan")
    private String sahkanKataLaluan;

    public String getNoPengenalan() { return noPengenalan; }
    public void setNoPengenalan(String v) { this.noPengenalan = v; }
    public String getEmel() { return emel; }
    public void setEmel(String v) { this.emel = v; }
    public String getNama() { return nama; }
    public void setNama(String v) { this.nama = v; }
    public String getNoTelefon() { return noTelefon; }
    public void setNoTelefon(String v) { this.noTelefon = v; }
    public String getKataLaluan() { return kataLaluan; }
    public void setKataLaluan(String v) { this.kataLaluan = v; }
    public String getSahkanKataLaluan() { return sahkanKataLaluan; }
    public void setSahkanKataLaluan(String v) { this.sahkanKataLaluan = v; }
}
