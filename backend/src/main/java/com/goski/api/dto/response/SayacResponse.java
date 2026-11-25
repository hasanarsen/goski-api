package com.goski.api.dto.response;

import com.goski.api.entity.enums.SayacDurum;
import java.time.LocalDate;

public record SayacResponse(
        Long id,
        Long aboneId,
        String aboneNo,
        String aboneAdSoyad,
        String seriNo,
        String konum,
        LocalDate kurulumTarihi,
        SayacDurum durum,
        Boolean kacakSuphesi
) {
}
