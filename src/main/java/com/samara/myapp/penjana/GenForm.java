package com.samara.myapp.penjana;

import java.util.ArrayList;
import java.util.List;

/** Input skrin penjana CRUD. */
public class GenForm {
    private String entiti;
    private String label;
    private String jadual;
    private String kodModul;
    private String ikon = "bi bi-box";
    private String indukKod;
    private Integer susunan = 99;
    private boolean api = true;
    private boolean menu = true;
    private boolean jadualSedia;
    private Integer versi;
    private List<LajurForm> lajur = new ArrayList<>();

    public String getEntiti() { return entiti; }
    public void setEntiti(String v) { this.entiti = v; }
    public String getLabel() { return label; }
    public void setLabel(String v) { this.label = v; }
    public String getJadual() { return jadual; }
    public void setJadual(String v) { this.jadual = v; }
    public String getKodModul() { return kodModul; }
    public void setKodModul(String v) { this.kodModul = v; }
    public String getIkon() { return ikon; }
    public void setIkon(String v) { this.ikon = v; }
    public String getIndukKod() { return indukKod; }
    public void setIndukKod(String v) { this.indukKod = v; }
    public Integer getSusunan() { return susunan; }
    public void setSusunan(Integer v) { this.susunan = v; }
    public boolean isApi() { return api; }
    public void setApi(boolean v) { this.api = v; }
    public boolean isMenu() { return menu; }
    public void setMenu(boolean v) { this.menu = v; }
    public boolean isJadualSedia() { return jadualSedia; }
    public void setJadualSedia(boolean v) { this.jadualSedia = v; }
    public Integer getVersi() { return versi; }
    public void setVersi(Integer v) { this.versi = v; }
    public List<LajurForm> getLajur() { return lajur; }
    public void setLajur(List<LajurForm> v) { this.lajur = v; }
}
