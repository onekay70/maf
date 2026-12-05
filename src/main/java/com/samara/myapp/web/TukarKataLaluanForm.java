package com.samara.myapp.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class TukarKataLaluanForm {
    @NotBlank(message = "Kata laluan semasa wajib")
    private String kataLaluanSemasa;

    @NotBlank(message = "Kata laluan baharu wajib")
    @Size(min = 8, max = 100, message = "Kata laluan mesti 8-100 aksara")
    private String kataLaluanBaharu;

    @NotBlank(message = "Sahkan kata laluan baharu")
    private String sahihKataLaluanBaharu;

    public String getKataLaluanSemasa() { return kataLaluanSemasa; }
    public void setKataLaluanSemasa(String v) { this.kataLaluanSemasa = v; }
    public String getKataLaluanBaharu() { return kataLaluanBaharu; }
    public void setKataLaluanBaharu(String v) { this.kataLaluanBaharu = v; }
    public String getSahihKataLaluanBaharu() { return sahihKataLaluanBaharu; }
    public void setSahihKataLaluanBaharu(String v) { this.sahihKataLaluanBaharu = v; }
}
