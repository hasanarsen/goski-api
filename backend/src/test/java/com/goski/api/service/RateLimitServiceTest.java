package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.goski.api.exception.TooManyRequestsException;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class RateLimitServiceTest {

    private static final String LOGIN_KEY = "rate_limit:login:abone@example.com";
    private static final int MAX_ATTEMPTS = 5;
    private static final long WINDOW_SECONDS = 60L;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private RateLimitService rateLimitService;

    @BeforeEach
    void setUp() {
        rateLimitService = new RateLimitService(redisTemplate, MAX_ATTEMPTS, WINDOW_SECONDS);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void allowsAttemptsBelowLimitAndNormalizesEmail() {
        when(valueOperations.increment(LOGIN_KEY)).thenReturn(2L);

        assertDoesNotThrow(() -> rateLimitService.checkLoginRateLimit("  Abone@Example.COM  "));

        verify(valueOperations).increment(LOGIN_KEY);
    }

    @Test
    void setsExpirationOnFirstAttempt() {
        when(valueOperations.increment(LOGIN_KEY)).thenReturn(1L);

        rateLimitService.checkLoginRateLimit("Abone@Example.com");

        verify(redisTemplate).expire(LOGIN_KEY, Duration.ofSeconds(WINDOW_SECONDS));
    }

    @Test
    void throwsWhenAttemptLimitIsExceeded() {
        when(valueOperations.increment(LOGIN_KEY)).thenReturn(6L);

        assertThrows(
                TooManyRequestsException.class,
                () -> rateLimitService.checkLoginRateLimit("abone@example.com")
        );
    }

    @Test
    void allowsLoginWhenRedisIsUnavailable() {
        when(valueOperations.increment(LOGIN_KEY))
                .thenThrow(new DataAccessResourceFailureException("Redis unavailable"));

        assertDoesNotThrow(() -> rateLimitService.checkLoginRateLimit("abone@example.com"));
    }

    @Test
    void allowsThreeArizaRequestsAndRejectsTheFourthUsingTheRequiredRedisKey() {
        String arizaKey = "ariza:abone@example.com";
        when(valueOperations.increment(arizaKey)).thenReturn(1L, 2L, 3L, 4L);

        assertDoesNotThrow(() -> rateLimitService.checkArizaRateLimit("abone@example.com"));
        assertDoesNotThrow(() -> rateLimitService.checkArizaRateLimit("abone@example.com"));
        assertDoesNotThrow(() -> rateLimitService.checkArizaRateLimit("abone@example.com"));
        assertThrows(
                TooManyRequestsException.class,
                () -> rateLimitService.checkArizaRateLimit("abone@example.com")
        );

        verify(redisTemplate).expire(arizaKey, Duration.ofSeconds(60));
    }
}
