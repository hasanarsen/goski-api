package com.goski.api.entity;

import com.goski.api.entity.enums.FaturaDurum;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "fatura")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Fatura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "abone_id", nullable = false)
    private Abone abone;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sayac_id", nullable = false)
    private Sayac sayac;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tarife_id", nullable = false)
    private Tarife tarife;

    @Column(name = "donem_baslangic", nullable = false)
    private LocalDate donemBaslangic;

    @Column(name = "donem_bitis", nullable = false)
    private LocalDate donemBitis;

    @Column(name = "tuketim_m3", nullable = false, precision = 14, scale = 3)
    private BigDecimal tuketimM3;

    @Column(name = "tutar", nullable = false, precision = 12, scale = 2)
    private BigDecimal tutar;

    @Column(name = "son_odeme_tarihi", nullable = false)
    private LocalDate sonOdemeTarihi;

    @Enumerated(EnumType.STRING)
    @Column(name = "durum", nullable = false, length = 20)
    private FaturaDurum durum;
}
