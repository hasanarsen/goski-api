package com.goski.api.dto.request;

import com.goski.api.entity.enums.OkumaKaynak;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record OkumaCreateRequest(
        @NotNull(message = "Sayaç kimliği zorunludur.")
        Long sayacId,
        @NotNull(message = "Okuma değeri zorunludur.")
        @DecimalMin(value = "0.0", message = "Okuma değeri sıfır veya daha büyük olmalıdır.")
        BigDecimal degerM3,
        OffsetDateTime okumaZamani,
        @NotNull(message = "Okuma kaynağı zorunludur.")
        OkumaKaynak kaynak
) {
}
