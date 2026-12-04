package com.example.myapp.repo;

import com.example.myapp.domain.Otp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OtpRepository extends JpaRepository<Otp, Long> {
    Optional<Otp> findByRujukan(String rujukan);

    @Modifying
    @Query("update Otp o set o.digunakan = true where o.pengguna.id = :idPengguna and o.digunakan = false")
    int tamatkanSemua(@Param("idPengguna") Long idPengguna);
}
