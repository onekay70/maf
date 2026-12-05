package com.samara.myapp.modul.@@PKG@@;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Borang + pengesahan bagi @@LABEL@@. */
public class @@ENTITY@@Form {
    private Long id;

@@FORM_FIELDS@@
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

@@FORM_ACCESSORS@@}
