package com.goski.api.repository;

import com.goski.api.entity.Tarife;
import com.goski.api.entity.enums.AboneTipi;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TarifeRepository extends JpaRepository<Tarife, Long> {

    Optional<Tarife> findFirstByAboneTipiOrderByGecerlilikBaslangicDesc(AboneTipi aboneTipi);

    @Query("SELECT t FROM Tarife t WHERE t.aboneTipi = :aboneTipi "
            + "AND t.gecerlilikBaslangic <= :tarih "
            + "AND (t.gecerlilikBitis IS NULL OR t.gecerlilikBitis >= :tarih) "
            + "ORDER BY t.gecerlilikBaslangic DESC")
    List<Tarife> findGecerliTarifeler(
            @Param("aboneTipi") AboneTipi aboneTipi,
            @Param("tarih") LocalDate tarih
    );
}
