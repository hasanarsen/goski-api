package com.goski.api.repository;

import com.goski.api.entity.Sayac;
import com.goski.api.entity.enums.SayacDurum;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SayacRepository extends JpaRepository<Sayac, Long> {

    boolean existsBySeriNo(String seriNo);

    boolean existsBySeriNoAndIdNot(String seriNo, Long id);

    List<Sayac> findByAboneId(Long aboneId);

    List<Sayac> findByAboneKullaniciEmail(String email);

    List<Sayac> findByKacakSuphesiTrue();

    List<Sayac> findByDurum(SayacDurum durum);

    long countByDurum(SayacDurum durum);
}
