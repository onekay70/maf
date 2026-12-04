package com.example.myapp.service;

import com.example.myapp.domain.Pengguna;

public record TokenInfo(Pengguna pengguna, String token) {}
