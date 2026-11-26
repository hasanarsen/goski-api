package com.goski.api.dto.response;

import com.goski.api.entity.enums.ArizaDurum;
import com.goski.api.entity.enums.ArizaKategori;
import java.time.OffsetDateTime;

public record ArizaResponse(
        Long id,
        Long aboneId,
        String aboneNo,
        String aboneAdSoyad,
        Long atananPersonelId,
        String atananPersonelEmail,
        String baslik,
        String aciklama,
        ArizaKategori kategori,
        ArizaDurum durum,
        OffsetDateTime olusturmaZamani,
        OffsetDateTime cozumZamani
) {
}
