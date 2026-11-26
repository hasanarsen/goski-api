package com.goski.api.dto.request;

import com.goski.api.entity.enums.ArizaKategori;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ArizaCreateRequest(
        @NotNull @Positive Long aboneId,
        @NotBlank @Size(max = 255) String baslik,
        @NotBlank @Size(max = 5000) String aciklama,
        @NotNull ArizaKategori kategori
) {
}
