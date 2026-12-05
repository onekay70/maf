package com.samara.myapp.penjana;

/** Satu lajur jadual dalam borang penjana. */
public class LajurForm {
    private String nama;
    private String label;
    private String jenis = "STRING";
    private String panjang;
    private boolean wajib;
    private boolean unik;
    private boolean papar = true;
    private boolean cari;

    public String getNama() { return nama; }
    public void setNama(String v) { this.nama = v; }
    public String getLabel() { return label; }
    public void setLabel(String v) { this.label = v; }
    public String getJenis() { return jenis; }
    public void setJenis(String v) { this.jenis = v; }
    public String getPanjang() { return panjang; }
    public void setPanjang(String v) { this.panjang = v; }
    public boolean isWajib() { return wajib; }
    public void setWajib(boolean v) { this.wajib = v; }
    public boolean isUnik() { return unik; }
    public void setUnik(boolean v) { this.unik = v; }
    public boolean isPapar() { return papar; }
    public void setPapar(boolean v) { this.papar = v; }
    public boolean isCari() { return cari; }
    public void setCari(boolean v) { this.cari = v; }
}
