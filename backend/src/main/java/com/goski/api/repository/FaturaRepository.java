package com.goski.api.repository;

import com.goski.api.entity.Fatura;
import com.goski.api.entity.enums.FaturaDurum;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FaturaRepository extends JpaRepository<Fatura, Long> {

    boolean existsBySayacIdAndDonemBitis(Long sayacId, LocalDate donemBitis);

    List<Fatura> findByDurumAndSonOdemeTarihiBefore(FaturaDurum durum, LocalDate tarih);

    List<Fatura> findByAboneKullaniciIdOrderByDonemBitisDesc(Long kullaniciId);
}
