package com.goski.api.dto.request;

import com.goski.api.entity.enums.SayacDurum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record SayacCreateRequest(
        @NotNull Long aboneId,
        @NotBlank @Size(max = 100) String seriNo,
        @NotBlank String konum,
        @NotNull LocalDate kurulumTarihi,
        @NotNull SayacDurum durum
) {
}
