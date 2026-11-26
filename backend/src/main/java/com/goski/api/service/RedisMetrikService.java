package com.goski.api.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedisMetrikService {

    private static final String SON_OKUMA_KEY_PREFIX = "sayac:son_okuma:";
    private static final String GUNLUK_TUKETIM_KEY_PREFIX = "dashboard:gunluk_tuketim:";

    private final StringRedisTemplate redisTemplate;

    public void yeniOkumaKaydedildi(
            Long sayacId,
            BigDecimal degerM3,
            OffsetDateTime okumaZamani,
            BigDecimal oncekiDegerM3
    ) {
        try {
            redisTemplate.opsForValue().set(
                    SON_OKUMA_KEY_PREFIX + sayacId,
                    degerM3.toPlainString()
            );
        } catch (DataAccessException exception) {
            log.warn("Son sayaç okuması Redis'e yazılamadı. sayaçId={}", sayacId, exception);
        }

        LocalDate bugun = LocalDate.now();
        if (okumaZamani.atZoneSameInstant(ZoneId.systemDefault()).toLocalDate().equals(bugun)
                && oncekiDegerM3 != null) {
            BigDecimal tuketimFarki = degerM3.subtract(oncekiDegerM3);
            if (tuketimFarki.signum() > 0) {
                String key = GUNLUK_TUKETIM_KEY_PREFIX + bugun;
                try {
                    redisTemplate.opsForValue().increment(key, tuketimFarki.doubleValue());
                    redisTemplate.expire(key, Duration.ofHours(48));
                } catch (DataAccessException exception) {
                    log.warn("Günlük sayaç tüketimi Redis'te güncellenemedi. sayaçId={}", sayacId, exception);
                }
            }
        }
    }

    public Optional<BigDecimal> gunlukTuketimiGetir(LocalDate tarih) {
        try {
            String value = redisTemplate.opsForValue().get(GUNLUK_TUKETIM_KEY_PREFIX + tarih);
            return value == null ? Optional.empty() : Optional.of(new BigDecimal(value));
        } catch (DataAccessException | NumberFormatException exception) {
            log.warn("Günlük sayaç tüketimi Redis'ten okunamadı. tarih={}", tarih, exception);
            return Optional.empty();
        }
    }
}
