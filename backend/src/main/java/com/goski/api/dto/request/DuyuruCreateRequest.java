package com.goski.api.dto.request;

import com.goski.api.entity.enums.DuyuruTuru;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;

public record DuyuruCreateRequest(
        @NotBlank String baslik,
        @NotBlank String icerik,
        @NotNull DuyuruTuru tur,
        @NotNull OffsetDateTime baslangicZamani,
        OffsetDateTime bitisZamani,
        @NotNull Boolean yayinda
) {
}
