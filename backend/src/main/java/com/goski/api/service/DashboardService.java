package com.goski.api.service;

import com.goski.api.dto.response.DashboardResponse;
import com.goski.api.dto.response.SayacResponse;
import com.goski.api.entity.Okuma;
import com.goski.api.entity.Sayac;
import com.goski.api.entity.enums.ArizaDurum;
import com.goski.api.entity.enums.SayacDurum;
import com.goski.api.repository.AboneRepository;
import com.goski.api.repository.ArizaRepository;
import com.goski.api.repository.OkumaRepository;
import com.goski.api.repository.SayacRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final RedisMetrikService redisMetrikService;
    private final OkumaRepository okumaRepository;
    private final ArizaRepository arizaRepository;
    private final AboneRepository aboneRepository;
    private final SayacRepository sayacRepository;

    public DashboardResponse dashboardGetir() {
        List<SayacResponse> kacakSupheliSayaclar = sayacRepository.findByKacakSuphesiTrue().stream()
                .map(this::toSayacResponse)
                .toList();

        return new DashboardResponse(
                gunlukToplamTuketimGetir(LocalDate.now()),
                arizaRepository.countByDurum(ArizaDurum.ACIK),
                aboneRepository.count(),
                sayacRepository.countByDurum(SayacDurum.AKTIF),
                kacakSupheliSayaclar.size(),
                kacakSupheliSayaclar
        );
    }

    private BigDecimal gunlukToplamTuketimGetir(LocalDate tarih) {
        return redisMetrikService.gunlukTuketimiGetir(tarih)
                .orElseGet(() -> veritabanindanGunlukTuketimHesapla(tarih))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal veritabanindanGunlukTuketimHesapla(LocalDate tarih) {
        ZoneId zoneId = ZoneId.systemDefault();
        OffsetDateTime gunBaslangici = tarih.atStartOfDay(zoneId).toOffsetDateTime();
        OffsetDateTime ertesiGunBaslangici = tarih.plusDays(1).atStartOfDay(zoneId).toOffsetDateTime();

        Map<Long, Okuma> sonOkumalar = new HashMap<>();
        for (Okuma okuma : okumaRepository.findByOkumaZamaniGreaterThanEqualAndOkumaZamaniLessThan(
                gunBaslangici,
                ertesiGunBaslangici
        )) {
            sonOkumalar.merge(
                    okuma.getSayac().getId(),
                    okuma,
                    (mevcut, yeni) -> mevcut.getOkumaZamani().isAfter(yeni.getOkumaZamani()) ? mevcut : yeni
            );
        }

        BigDecimal toplamTuketim = BigDecimal.ZERO;
        for (Map.Entry<Long, Okuma> entry : sonOkumalar.entrySet()) {
            Okuma sonOkuma = entry.getValue();
            Okuma oncekiOkuma = okumaRepository.findFirstBySayacIdAndOkumaZamaniBeforeOrderByOkumaZamaniDesc(
                    entry.getKey(),
                    gunBaslangici
            ).orElse(null);
            if (oncekiOkuma != null) {
                BigDecimal fark = sonOkuma.getDegerM3().subtract(oncekiOkuma.getDegerM3());
                if (fark.signum() > 0) {
                    toplamTuketim = toplamTuketim.add(fark);
                }
            }
        }
        return toplamTuketim.setScale(2, RoundingMode.HALF_UP);
    }

    private SayacResponse toSayacResponse(Sayac sayac) {
        var abone = sayac.getAbone();
        return new SayacResponse(
                sayac.getId(),
                abone.getId(),
                abone.getAboneNo(),
                abone.getAdSoyad(),
                sayac.getSeriNo(),
                sayac.getKonum(),
                sayac.getKurulumTarihi(),
                sayac.getDurum(),
                sayac.getKacakSuphesi()
        );
    }
}
