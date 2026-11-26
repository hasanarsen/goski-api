package com.goski.api.dto.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TuketimNoktasiResponse(
        OffsetDateTime okumaZamani,
        String donem,
        BigDecimal endeksM3,
        BigDecimal tuketimM3
) {
}
