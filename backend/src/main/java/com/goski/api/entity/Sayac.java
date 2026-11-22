package com.goski.api.entity;

import com.goski.api.entity.enums.SayacDurum;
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
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sayac")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Sayac {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "abone_id", nullable = false)
    private Abone abone;

    @Column(name = "seri_no", nullable = false, unique = true, length = 100)
    private String seriNo;

    @Column(name = "konum", nullable = false, columnDefinition = "text")
    private String konum;

    @Column(name = "kurulum_tarihi", nullable = false)
    private LocalDate kurulumTarihi;

    @Enumerated(EnumType.STRING)
    @Column(name = "durum", nullable = false, length = 20)
    private SayacDurum durum;

    @Builder.Default
    @Column(name = "kacak_suphesi", nullable = false)
    private Boolean kacakSuphesi = false;
}
