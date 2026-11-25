package com.goski.api.dto.response;

import com.goski.api.entity.enums.OdemeYontem;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record OdemeResponse(
        Long id,
        Long faturaId,
        BigDecimal tutar,
        OffsetDateTime odemeZamani,
        OdemeYontem yontem,
        String referansNo
) {
}
