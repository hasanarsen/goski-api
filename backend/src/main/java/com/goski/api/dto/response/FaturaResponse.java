package com.goski.api.dto.response;

import com.goski.api.entity.enums.FaturaDurum;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record FaturaResponse(
        Long id,
        Long aboneId,
        String aboneNo,
        Long sayacId,
        String sayacSeriNo,
        Long tarifeId,
        String tarifeAdi,
        LocalDate donemBaslangic,
        LocalDate donemBitis,
        BigDecimal tuketimM3,
        BigDecimal tutar,
        LocalDate sonOdemeTarihi,
        FaturaDurum durum,
        List<OdemeResponse> odemeler
) {
}
