package com.example.myapp.service;

import java.util.ArrayList;
import java.util.List;

public class MenuItem {
    private final String label;
    private final String url;
    private final String ikon;
    private int order;
    private boolean active;
    private final List<MenuItem> children = new ArrayList<>();

    public MenuItem(String label, String url, String ikon, int order) {
        this.label = label;
        this.url = url;
        this.ikon = (ikon == null || ikon.isBlank()) ? "bi bi-circle" : ikon;
        this.order = order;
    }

    public String getLabel() { return label; }
    public String getUrl() { return url; }
    public String getIkon() { return ikon; }
    public int getOrder() { return order; }
    public void setOrder(int order) { this.order = order; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public List<MenuItem> getChildren() { return children; }
    public boolean hasChildren() { return !children.isEmpty(); }
}
