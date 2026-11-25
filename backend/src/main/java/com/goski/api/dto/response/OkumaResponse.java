package com.goski.api.dto.response;

import com.goski.api.entity.enums.OkumaKaynak;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record OkumaResponse(
        Long id,
        Long sayacId,
        String sayacSeriNo,
        BigDecimal degerM3,
        OffsetDateTime okumaZamani,
        OkumaKaynak kaynak,
        String okuyanPersonelEmail,
        Boolean sayacKacakSuphesi
) {
}
