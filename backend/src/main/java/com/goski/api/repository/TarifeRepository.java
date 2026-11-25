package com.goski.api.repository;

import com.goski.api.entity.Tarife;
import com.goski.api.entity.enums.AboneTipi;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TarifeRepository extends JpaRepository<Tarife, Long> {

    Optional<Tarife> findFirstByAboneTipiOrderByGecerlilikBaslangicDesc(AboneTipi aboneTipi);
}
