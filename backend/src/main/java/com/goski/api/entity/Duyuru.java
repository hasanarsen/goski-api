package com.goski.api.entity;

import com.goski.api.entity.enums.DuyuruTuru;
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
@Table(name = "duyuru")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Duyuru {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "yayinlayan_id", nullable = false)
    private Kullanici yayinlayan;

    @Column(name = "baslik", nullable = false, length = 255)
    private String baslik;

    @Column(name = "icerik", nullable = false, columnDefinition = "text")
    private String icerik;

    @Enumerated(EnumType.STRING)
    @Column(name = "tur", nullable = false, length = 20)
    private DuyuruTuru tur;

    @Column(name = "baslangic_zamani", nullable = false)
    private OffsetDateTime baslangicZamani;

    @Column(name = "bitis_zamani")
    private OffsetDateTime bitisZamani;

    @Builder.Default
    @Column(name = "yayinda", nullable = false)
    private Boolean yayinda = true;
}
