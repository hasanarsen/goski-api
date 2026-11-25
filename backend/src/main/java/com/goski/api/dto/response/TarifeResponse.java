package com.goski.api.dto.response;

import com.goski.api.entity.enums.AboneTipi;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TarifeResponse(
        Long id,
        String ad,
        AboneTipi aboneTipi,
        LocalDate gecerlilikBaslangic,
        LocalDate gecerlilikBitis,
        BigDecimal sabitBedel,
        List<TarifeKademeResponse> kademeler
) {
}
