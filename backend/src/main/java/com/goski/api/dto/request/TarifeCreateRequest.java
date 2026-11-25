package com.goski.api.dto.request;

import com.goski.api.entity.enums.AboneTipi;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record TarifeCreateRequest(
        @NotBlank @Size(max = 150) String ad,
        @NotNull AboneTipi aboneTipi,
        @NotNull LocalDate gecerlilikBaslangic,
        LocalDate gecerlilikBitis,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal sabitBedel
) {
}
