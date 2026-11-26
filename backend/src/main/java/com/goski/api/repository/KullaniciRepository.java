package com.goski.api.repository;

import com.goski.api.entity.Kullanici;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KullaniciRepository extends JpaRepository<Kullanici, Long> {

    Optional<Kullanici> findByEmail(String email);

    List<Kullanici> findByAktifTrue();

    boolean existsByEmail(String email);
}
