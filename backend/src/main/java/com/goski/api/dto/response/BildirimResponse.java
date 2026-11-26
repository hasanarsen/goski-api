package com.goski.api.dto.response;

import com.goski.api.entity.enums.BildirimTuru;
import java.time.OffsetDateTime;

public record BildirimResponse(
        Long id,
        Long kullaniciId,
        String baslik,
        String mesaj,
        BildirimTuru tur,
        Boolean okundu,
        OffsetDateTime olusturmaZamani,
        OffsetDateTime okunmaZamani
) {
}
