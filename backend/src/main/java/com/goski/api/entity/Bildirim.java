package com.goski.api.entity;

import com.goski.api.entity.enums.BildirimTuru;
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
@Table(name = "bildirim")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bildirim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kullanici_id", nullable = false)
    private Kullanici kullanici;

    @Column(name = "baslik", nullable = false, length = 200)
    private String baslik;

    @Column(name = "mesaj", nullable = false, columnDefinition = "text")
    private String mesaj;

    @Enumerated(EnumType.STRING)
    @Column(name = "tur", nullable = false, length = 30)
    private BildirimTuru tur;

    @Builder.Default
    @Column(name = "okundu", nullable = false)
    private Boolean okundu = false;

    @Column(name = "olusturma_zamani", nullable = false)
    private OffsetDateTime olusturmaZamani;

    @Column(name = "okunma_zamani")
    private OffsetDateTime okunmaZamani;
}
