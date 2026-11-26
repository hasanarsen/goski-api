package com.goski.api.dto.response;

import com.goski.api.entity.enums.DuyuruTuru;
import java.time.OffsetDateTime;

public record DuyuruResponse(
        Long id,
        String baslik,
        String icerik,
        DuyuruTuru tur,
        OffsetDateTime baslangicZamani,
        OffsetDateTime bitisZamani,
        Boolean yayinda,
        String yayinlayanEmail
) {
}
