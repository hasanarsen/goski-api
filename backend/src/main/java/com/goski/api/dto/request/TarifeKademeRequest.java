package com.goski.api.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record TarifeKademeRequest(
        @NotNull @PositiveOrZero @Digits(integer = 11, fraction = 3) BigDecimal altLimitM3,
        @PositiveOrZero @Digits(integer = 11, fraction = 3) BigDecimal ustLimitM3,
        @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 4) BigDecimal birimFiyat
) {
}
