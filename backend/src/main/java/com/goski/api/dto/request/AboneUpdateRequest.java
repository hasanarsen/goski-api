package com.goski.api.dto.request;

import com.goski.api.entity.enums.AboneTipi;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AboneUpdateRequest(
        @NotNull Long kullaniciId,
        @NotBlank @Size(max = 50) String aboneNo,
        @NotBlank @Size(max = 255) String adSoyad,
        @NotBlank @Pattern(regexp = "\\d{11}") String tcNo,
        @NotBlank @Size(max = 30) String telefon,
        @NotBlank String adres,
        @NotNull AboneTipi aboneTipi
) {
}
