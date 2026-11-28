package com.goski.api.dto.response;

import com.goski.api.entity.enums.AboneTipi;
import com.goski.api.entity.enums.AboneDurum;

public record AboneResponse(
        Long id,
        Long kullaniciId,
        String kullaniciEmail,
        String aboneNo,
        String adSoyad,
        String tcNo,
        String telefon,
        String adres,
        AboneTipi aboneTipi,
        AboneDurum durum,
        String redNedeni
) {
}
