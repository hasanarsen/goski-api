package com.goski.api.dto.response;

import com.goski.api.entity.enums.AboneTipi;

public record AboneResponse(
        Long id,
        Long kullaniciId,
        String kullaniciEmail,
        String aboneNo,
        String adSoyad,
        String tcNo,
        String telefon,
        String adres,
        AboneTipi aboneTipi
) {
}
