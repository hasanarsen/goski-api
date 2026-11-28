package com.goski.api.repository;

import com.goski.api.entity.Sayac;
import com.goski.api.entity.enums.SayacDurum;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SayacRepository extends JpaRepository<Sayac, Long> {

    boolean existsBySeriNo(String seriNo);

    boolean existsBySeriNoAndIdNot(String seriNo, Long id);

    Optional<Sayac> findBySeriNoIgnoreCase(String seriNo);

    List<Sayac> findByAboneId(Long aboneId);

    List<Sayac> findByAboneKullaniciEmail(String email);

    List<Sayac> findByKacakSuphesiTrue();

    @EntityGraph(attributePaths = "abone")
    List<Sayac> findByDurum(SayacDurum durum);

    long countByDurum(SayacDurum durum);
}
