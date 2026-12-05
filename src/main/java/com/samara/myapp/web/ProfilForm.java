package com.samara.myapp.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ProfilForm {
    @NotBlank(message = "Nama wajib")
    @Size(max = 100, message = "Maksimum 100 aksara")
    private String nama;

    @NotBlank(message = "Emel wajib")
    @Email(message = "Emel tidak sah")
    @Size(max = 150, message = "Maksimum 150 aksara")
    private String emel;

    @Pattern(regexp = "^[0-9+\\-() ]{0,20}$", message = "Nombor telefon tidak sah")
    private String telefon;

    /** Hanya diperlukan apabila emel ditukar (disemak dalam controller). */
    private String kataLaluanSemasa;

    public String getNama() { return nama; }
    public void setNama(String v) { this.nama = v; }
    public String getEmel() { return emel; }
    public void setEmel(String v) { this.emel = v; }
    public String getTelefon() { return telefon; }
    public void setTelefon(String v) { this.telefon = v; }
    public String getKataLaluanSemasa() { return kataLaluanSemasa; }
    public void setKataLaluanSemasa(String v) { this.kataLaluanSemasa = v; }
}
