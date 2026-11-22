package com.goski.api.entity;

import com.goski.api.entity.enums.OdemeYontem;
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
import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "odeme")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Odeme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fatura_id", nullable = false)
    private Fatura fatura;

    @Column(name = "tutar", nullable = false, precision = 12, scale = 2)
    private BigDecimal tutar;

    @Column(name = "odeme_zamani", nullable = false)
    private OffsetDateTime odemeZamani;

    @Enumerated(EnumType.STRING)
    @Column(name = "yontem", nullable = false, length = 20)
    private OdemeYontem yontem;

    @Column(name = "referans_no", nullable = false, unique = true, length = 100)
    private String referansNo;
}
