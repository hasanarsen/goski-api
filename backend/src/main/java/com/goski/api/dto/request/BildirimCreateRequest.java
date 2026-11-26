package com.goski.api.dto.request;

import com.goski.api.entity.enums.BildirimTuru;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BildirimCreateRequest(
        Long kullaniciId,
        @NotBlank @Size(max = 200) String baslik,
        @NotBlank String mesaj,
        @NotNull BildirimTuru tur
) {
}
