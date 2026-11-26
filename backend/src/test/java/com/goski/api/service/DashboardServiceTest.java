package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.goski.api.dto.response.DashboardResponse;
import com.goski.api.entity.Abone;
import com.goski.api.entity.Okuma;
import com.goski.api.entity.Sayac;
import com.goski.api.entity.enums.ArizaDurum;
import com.goski.api.entity.enums.SayacDurum;
import com.goski.api.repository.AboneRepository;
import com.goski.api.repository.ArizaRepository;
import com.goski.api.repository.OkumaRepository;
import com.goski.api.repository.SayacRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private RedisMetrikService redisMetrikService;

    @Mock
    private OkumaRepository okumaRepository;

    @Mock
    private ArizaRepository arizaRepository;

    @Mock
    private AboneRepository aboneRepository;

    @Mock
    private SayacRepository sayacRepository;

    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardService(
                redisMetrikService,
                okumaRepository,
                arizaRepository,
                aboneRepository,
                sayacRepository
        );
        when(sayacRepository.findByKacakSuphesiTrue()).thenReturn(List.of(kacakSupheliSayac()));
        when(arizaRepository.countByDurum(ArizaDurum.ACIK)).thenReturn(2L);
        when(aboneRepository.count()).thenReturn(10L);
        when(sayacRepository.countByDurum(SayacDurum.AKTIF)).thenReturn(8L);
    }

    @Test
    void usesRedisDailyConsumptionWhenAvailable() {
        when(redisMetrikService.gunlukTuketimiGetir(LocalDate.now()))
                .thenReturn(Optional.of(new BigDecimal("15.25")));

        DashboardResponse response = dashboardService.dashboardGetir();

        assertEquals(new BigDecimal("15.25"), response.gunlukToplamTuketimM3());
        assertEquals(2L, response.acikArizaSayisi());
        assertEquals(10L, response.toplamAboneSayisi());
        assertEquals(8L, response.aktifSayacSayisi());
        assertEquals(1, response.kacakSupheliSayacSayisi());
        assertEquals(1, response.kacakSupheliSayaclar().size());
        assertEquals(31L, response.kacakSupheliSayaclar().get(0).id());
        assertEquals(5L, response.kacakSupheliSayaclar().get(0).aboneId());
        assertEquals("AB-5", response.kacakSupheliSayaclar().get(0).aboneNo());
        assertEquals("Abone 5", response.kacakSupheliSayaclar().get(0).aboneAdSoyad());
        assertEquals(Boolean.TRUE, response.kacakSupheliSayaclar().get(0).kacakSuphesi());
        verify(okumaRepository, org.mockito.Mockito.never())
                .findByOkumaZamaniGreaterThanEqualAndOkumaZamaniLessThan(any(), any());
    }

    @Test
    void fallsBackToLatestDailyReadingMinusPreviousReading() {
        OffsetDateTime todayReadingTime = LocalDate.now().atTime(10, 0).atZone(
                java.time.ZoneId.systemDefault()
        ).toOffsetDateTime();
        Okuma todayReading = okuma(19L, new BigDecimal("125.50"), todayReadingTime);
        Okuma previousReading = okuma(
                19L,
                new BigDecimal("123.00"),
                todayReadingTime.minusDays(1)
        );
        when(redisMetrikService.gunlukTuketimiGetir(LocalDate.now())).thenReturn(Optional.empty());
        when(okumaRepository.findByOkumaZamaniGreaterThanEqualAndOkumaZamaniLessThan(any(), any()))
                .thenReturn(List.of(todayReading));
        when(okumaRepository.findFirstBySayacIdAndOkumaZamaniBeforeOrderByOkumaZamaniDesc(
                eq(19L),
                any(OffsetDateTime.class)
        )).thenReturn(Optional.of(previousReading));

        DashboardResponse response = dashboardService.dashboardGetir();

        assertEquals(new BigDecimal("2.50"), response.gunlukToplamTuketimM3());
        assertEquals(2L, response.acikArizaSayisi());
        assertEquals(10L, response.toplamAboneSayisi());
        assertEquals(8L, response.aktifSayacSayisi());
        assertEquals(1, response.kacakSupheliSayacSayisi());
        assertEquals(1, response.kacakSupheliSayaclar().size());
    }

    private Sayac kacakSupheliSayac() {
        return Sayac.builder()
                .id(31L)
                .abone(Abone.builder().id(5L).aboneNo("AB-5").adSoyad("Abone 5").build())
                .seriNo("SAYAC-31")
                .konum("Merkez")
                .kurulumTarihi(LocalDate.now().minusYears(1))
                .durum(SayacDurum.AKTIF)
                .kacakSuphesi(true)
                .build();
    }

    private Okuma okuma(Long sayacId, BigDecimal value, OffsetDateTime time) {
        return Okuma.builder()
                .sayac(Sayac.builder().id(sayacId).build())
                .degerM3(value)
                .okumaZamani(time)
                .build();
    }
}
