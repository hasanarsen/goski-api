package com.goski.api.entity;

import com.goski.api.entity.enums.OkumaKaynak;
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
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "okuma",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_okuma_sayac_zamani",
                columnNames = {"sayac_id", "okuma_zamani"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Okuma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sayac_id", nullable = false)
    private Sayac sayac;

    @Column(name = "deger_m3", nullable = false, precision = 14, scale = 3)
    private BigDecimal degerM3;

    @Column(name = "okuma_zamani", nullable = false)
    private OffsetDateTime okumaZamani;

    @Enumerated(EnumType.STRING)
    @Column(name = "kaynak", nullable = false, length = 20)
    private OkumaKaynak kaynak;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "okuyan_personel_id")
    private Kullanici okuyanPersonel;
}
