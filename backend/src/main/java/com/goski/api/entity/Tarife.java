package com.goski.api.entity;

import com.goski.api.entity.enums.AboneTipi;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tarife")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tarife {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ad", nullable = false, length = 150)
    private String ad;

    @Enumerated(EnumType.STRING)
    @Column(name = "abone_tipi", nullable = false, length = 20)
    private AboneTipi aboneTipi;

    @Column(name = "gecerlilik_baslangic", nullable = false)
    private LocalDate gecerlilikBaslangic;

    @Column(name = "gecerlilik_bitis")
    private LocalDate gecerlilikBitis;

    @Column(name = "sabit_bedel", nullable = false, precision = 12, scale = 2)
    private BigDecimal sabitBedel;
}
