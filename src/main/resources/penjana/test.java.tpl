package com.samara.myapp.modul.@@PKG@@;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Ujian asap dijana oleh Penjana CRUD.
 * Semak laluan asas dan nama view. Tambah ujian simpan/padam mengikut keperluan.
 */
class @@ENTITY@@ControllerTest {

    private @@ENTITY@@Service service;
    private MockMvc mvc;

    @BeforeEach
    void sedia() {
        service = Mockito.mock(@@ENTITY@@Service.class);
        mvc = MockMvcBuilders.standaloneSetup(new @@ENTITY@@Controller(service)).build();
    }

    @Test
    void senaraiMemaparkanView() throws Exception {
        when(service.cari(anyString(), any(Pageable.class))).thenReturn(Page.empty());
        mvc.perform(get("/admin/@@SLUG@@"))
                .andExpect(status().isOk())
                .andExpect(view().name("modul/@@PKG@@/list"));
    }

    @Test
    void borangBaharuMemaparkanView() throws Exception {
        mvc.perform(get("/admin/@@SLUG@@/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("modul/@@PKG@@/form"))
                .andExpect(model().attributeExists("form"));
    }
}
