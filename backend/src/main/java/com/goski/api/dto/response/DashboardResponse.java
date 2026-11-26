package com.goski.api.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record DashboardResponse(
        BigDecimal gunlukToplamTuketimM3,
        long acikArizaSayisi,
        long toplamAboneSayisi,
        long aktifSayacSayisi,
        int kacakSupheliSayacSayisi,
        List<SayacResponse> kacakSupheliSayaclar
) {
}
