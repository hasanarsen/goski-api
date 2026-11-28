package com.goski.api.repository;

import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.Rol;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KullaniciRepository extends JpaRepository<Kullanici, Long> {

    Optional<Kullanici> findByEmail(String email);

    List<Kullanici> findByAktifTrue();

    List<Kullanici> findByRolAndAktifTrueOrderByEmailAsc(Rol rol);

    List<Kullanici> findByAktifTrueOrderByEmailAsc();

    List<Kullanici> findAllByOrderByOlusturmaTarihiDesc();

    List<Kullanici> findByRolOrderByOlusturmaTarihiDesc(Rol rol);

    boolean existsByEmail(String email);
}
