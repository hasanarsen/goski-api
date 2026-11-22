package com.goski.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "tarife_kademe",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_tarife_kademe_alt_limit",
                columnNames = {"tarife_id", "alt_limit_m3"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TarifeKademe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tarife_id", nullable = false)
    private Tarife tarife;

    @Column(name = "alt_limit_m3", nullable = false, precision = 14, scale = 3)
    private BigDecimal altLimitM3;

    @Column(name = "ust_limit_m3", precision = 14, scale = 3)
    private BigDecimal ustLimitM3;

    @Column(name = "birim_fiyat", nullable = false, precision = 12, scale = 4)
    private BigDecimal birimFiyat;
}
