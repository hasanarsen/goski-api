package com.goski.api.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

import com.goski.api.dto.response.DuyuruResponse;
import com.goski.api.dto.response.TarifeKademeResponse;
import com.goski.api.dto.response.TarifeResponse;
import com.goski.api.entity.enums.AboneTipi;
import com.goski.api.entity.enums.DuyuruTuru;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;

class RedisCacheConfigTest {

    @Test
    void cacheValueSerializerSupportsRecordsAndOffsetDateTimeWithoutRedis() {
        RedisCacheManager cacheManager = (RedisCacheManager) new RedisCacheConfig()
                .cacheManager(mock(RedisConnectionFactory.class));
        cacheManager.afterPropertiesSet();
        RedisCache cache = assertInstanceOf(RedisCache.class, cacheManager.getCache("duyurular"));
        var serializationPair = cache.getCacheConfiguration().getValueSerializationPair();
        DuyuruResponse expected = new DuyuruResponse(
                1L,
                "Planlı kesinti",
                "Bakım çalışması",
                DuyuruTuru.KESINTI,
                OffsetDateTime.parse("2026-11-26T09:00:00+03:00"),
                null,
                true,
                "personel@goski.gov.tr"
        );

        Object deserialized = serializationPair.read(serializationPair.write(List.of(expected)));

        assertInstanceOf(List.class, deserialized);
        Object response = ((List<?>) deserialized).getFirst();
        assertInstanceOf(DuyuruResponse.class, response);
        assertEquals(expected, response);
        assertNotNull(cache.getCacheConfiguration().getKeySerializationPair());
    }

    @Test
    void defaultJsonSerializerSupportsJavaTimeValuesWithoutRedis() {
        RedisCacheManager cacheManager = (RedisCacheManager) new RedisCacheConfig()
                .cacheManager(mock(RedisConnectionFactory.class));
        cacheManager.afterPropertiesSet();
        RedisCache cache = assertInstanceOf(RedisCache.class, cacheManager.getCache("java-time"));
        var serializationPair = cache.getCacheConfiguration().getValueSerializationPair();
        List<Object> expected = new ArrayList<>(List.of(
                LocalDate.parse("2026-11-26"),
                LocalDateTime.parse("2026-11-26T09:00:00")
        ));

        Object deserialized = serializationPair.read(serializationPair.write(expected));

        assertEquals(expected, deserialized);
    }

    @Test
    void tariffCacheSerializerSupportsRecordsAndLocalDateWithoutRedis() {
        RedisCacheManager cacheManager = (RedisCacheManager) new RedisCacheConfig()
                .cacheManager(mock(RedisConnectionFactory.class));
        cacheManager.afterPropertiesSet();
        RedisCache cache = assertInstanceOf(RedisCache.class, cacheManager.getCache("tarifeler"));
        var serializationPair = cache.getCacheConfiguration().getValueSerializationPair();
        TarifeResponse expected = new TarifeResponse(
                1L,
                "Konut tarifesi",
                AboneTipi.KONUT,
                LocalDate.parse("2026-01-01"),
                null,
                new BigDecimal("25.50"),
                List.of(new TarifeKademeResponse(
                        2L,
                        BigDecimal.ZERO,
                        new BigDecimal("10"),
                        new BigDecimal("4.25")
                ))
        );

        Object deserialized = serializationPair.read(serializationPair.write(List.of(expected)));

        assertInstanceOf(List.class, deserialized);
        assertEquals(expected, ((List<?>) deserialized).getFirst());
    }
}
