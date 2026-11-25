package com.goski.api.dto.response;

import java.math.BigDecimal;

public record TarifeKademeResponse(
        Long id,
        BigDecimal altLimitM3,
        BigDecimal ustLimitM3,
        BigDecimal birimFiyat
) {
}
