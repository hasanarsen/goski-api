package com.goski.api.entity;

import com.goski.api.entity.enums.ArizaDurum;
import com.goski.api.entity.enums.ArizaKategori;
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
import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ariza")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ariza {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "abone_id", nullable = false)
    private Abone abone;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atanan_personel_id")
    private Kullanici atananPersonel;

    @Column(name = "baslik", nullable = false, length = 255)
    private String baslik;

    @Column(name = "aciklama", nullable = false, columnDefinition = "text")
    private String aciklama;

    @Enumerated(EnumType.STRING)
    @Column(name = "kategori", nullable = false, length = 30)
    private ArizaKategori kategori;

    @Enumerated(EnumType.STRING)
    @Column(name = "durum", nullable = false, length = 20)
    private ArizaDurum durum;

    @Column(name = "olusturma_zamani", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime olusturmaZamani;

    @Column(name = "cozum_zamani")
    private OffsetDateTime cozumZamani;
}
