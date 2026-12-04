package com.example.myapp.api;

import com.example.myapp.domain.Auditable;

import java.time.LocalDateTime;

public record AuditView(String idDaftar, LocalDateTime tarikhDaftar, String idKemaskini, LocalDateTime tarikhKemaskini) {
    public static AuditView of(Auditable a) {
        return new AuditView(a.getIdDaftar(), a.getTarikhDaftar(), a.getIdKemaskini(), a.getTarikhKemaskini());
    }
}
