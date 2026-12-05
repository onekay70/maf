package com.samara.myapp.service;

import com.samara.myapp.domain.Pengguna;

public record TokenInfo(Pengguna pengguna, String token) {}
