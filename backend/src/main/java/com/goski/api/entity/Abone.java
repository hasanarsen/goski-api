package com.goski.api.entity;

import com.goski.api.entity.enums.AboneTipi;
import com.goski.api.entity.enums.AboneDurum;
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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "abone")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Abone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kullanici_id", nullable = false)
    private Kullanici kullanici;

    @Column(name = "abone_no", nullable = false, unique = true, length = 50)
    private String aboneNo;

    @Column(name = "ad_soyad", nullable = false, length = 255)
    private String adSoyad;

    @Column(name = "tc_no", nullable = false, length = 11)
    private String tcNo;

    @Column(name = "telefon", nullable = false, length = 30)
    private String telefon;

    @Column(name = "adres", nullable = false, columnDefinition = "text")
    private String adres;

    @Enumerated(EnumType.STRING)
    @Column(name = "abone_tipi", nullable = false, length = 20)
    private AboneTipi aboneTipi;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "durum", nullable = false, length = 20)
    private AboneDurum durum = AboneDurum.AKTIF;

    @Column(name = "red_nedeni", columnDefinition = "text")
    private String redNedeni;
}
