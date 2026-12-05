package com.example.myapp.service;

import com.example.myapp.domain.Pengguna;
import com.example.myapp.repo.PenggunaPerananRepository;
import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.security.KunciAkaunService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AppUserDetailsService implements UserDetailsService {
    private final PenggunaRepository penggunaRepo;
    private final PenggunaPerananRepository ppRepo;
    private final KunciAkaunService kunci;

    public AppUserDetailsService(PenggunaRepository penggunaRepo, PenggunaPerananRepository ppRepo,
                                 KunciAkaunService kunci) {
        this.penggunaRepo = penggunaRepo;
        this.ppRepo = ppRepo;
        this.kunci = kunci;
    }

    @Override
    public UserDetails loadUserByUsername(String noPengenalan) throws UsernameNotFoundException {
        Pengguna p = penggunaRepo.findByNoPengenalan(noPengenalan)
                .orElseThrow(() -> new UsernameNotFoundException("Pengguna tidak dijumpai: " + noPengenalan));
        String[] roles = ppRepo.findByPenggunaId(p.getId()).stream()
                .map(pp -> pp.getPeranan().getKod())
                .toArray(String[]::new);
        return User.withUsername(p.getNoPengenalan())
                .password(p.getKataLaluan())
                .roles(roles)
                .disabled(!p.isAktif())
                .accountLocked(kunci.dikunci(p.getNoPengenalan()))
                .build();
    }
}
