package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class RedisMetrikServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private RedisMetrikService redisMetrikService;

    @BeforeEach
    void setUp() {
        redisMetrikService = new RedisMetrikService(redisTemplate);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void writesLastReadingAndAddsPositiveCurrentDayConsumption() {
        LocalDate today = LocalDate.now();
        when(valueOperations.increment("dashboard:gunluk_tuketim:" + today, 2.5)).thenReturn(2.5);

        redisMetrikService.yeniOkumaKaydedildi(
                19L,
                new BigDecimal("125.50"),
                OffsetDateTime.now(),
                new BigDecimal("123.00")
        );

        verify(valueOperations).set("sayac:son_okuma:19", "125.50");
        verify(valueOperations).increment("dashboard:gunluk_tuketim:" + today, 2.5);
        verify(redisTemplate).expire("dashboard:gunluk_tuketim:" + today, Duration.ofHours(48));
    }

    @Test
    void firstReadingOnlyUpdatesLastReading() {
        redisMetrikService.yeniOkumaKaydedildi(19L, BigDecimal.TEN, OffsetDateTime.now(), null);

        verify(valueOperations).set("sayac:son_okuma:19", "10");
    }

    @Test
    void redisFailureDoesNotBreakReadingRecording() {
        doThrow(new DataAccessResourceFailureException("Redis unavailable"))
                .when(valueOperations).set("sayac:son_okuma:19", "10");

        assertDoesNotThrow(() ->
                redisMetrikService.yeniOkumaKaydedildi(19L, BigDecimal.TEN, OffsetDateTime.now(), null)
        );
    }

    @Test
    void readsDailyConsumptionAsBigDecimal() {
        when(valueOperations.get("dashboard:gunluk_tuketim:" + LocalDate.now())).thenReturn("12.50");

        assertEquals(
                Optional.of(new BigDecimal("12.50")),
                redisMetrikService.gunlukTuketimiGetir(LocalDate.now())
        );
    }
}
