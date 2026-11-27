package com.goski.api.repository;

import com.goski.api.entity.Fatura;
import com.goski.api.entity.enums.FaturaDurum;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FaturaRepository extends JpaRepository<Fatura, Long> {

    Optional<Fatura> findFirstBySayacIdOrderByDonemBitisDesc(Long sayacId);

    List<Fatura> findByDurumAndSonOdemeTarihiBefore(FaturaDurum durum, LocalDate tarih);

    List<Fatura> findByAboneKullaniciIdOrderByDonemBitisDesc(Long kullaniciId);

    List<Fatura> findByDurumOrderByDonemBitisDesc(FaturaDurum durum);

    List<Fatura> findByAboneKullaniciIdAndDurumOrderByDonemBitisDesc(
            Long kullaniciId,
            FaturaDurum durum
    );
}
