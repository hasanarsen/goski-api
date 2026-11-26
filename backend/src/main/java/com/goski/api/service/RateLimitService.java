package com.goski.api.service;

import com.goski.api.exception.TooManyRequestsException;
import java.time.Duration;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RateLimitService {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitService.class);
    private static final String LOGIN_KEY_PREFIX = "rate_limit:login:";
    private static final String ARIZA_KEY_PREFIX = "ariza:";
    private static final String TOO_MANY_REQUESTS_MESSAGE =
            "Çok fazla giriş denemesi yaptınız. Lütfen biraz bekleyip tekrar deneyin.";
    private static final String TOO_MANY_ARIZA_REQUESTS_MESSAGE =
            "Çok fazla arıza talebi oluşturdunuz. Lütfen biraz bekleyip tekrar deneyin.";

    private final StringRedisTemplate redisTemplate;
    private final int maxAttempts;
    private final long windowSeconds;

    public RateLimitService(
            StringRedisTemplate redisTemplate,
            @Value("${app.rate-limit.login.max-attempts}") int maxAttempts,
            @Value("${app.rate-limit.login.window-seconds}") long windowSeconds
    ) {
        this.redisTemplate = redisTemplate;
        this.maxAttempts = maxAttempts;
        this.windowSeconds = windowSeconds;
    }

    public void checkLoginRateLimit(String email) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        String key = LOGIN_KEY_PREFIX + normalizedEmail;

        try {
            Long attempts = redisTemplate.opsForValue().increment(key);
            if (Long.valueOf(1L).equals(attempts)) {
                redisTemplate.expire(key, Duration.ofSeconds(windowSeconds));
            }
            if (attempts != null && attempts > maxAttempts) {
                throw new TooManyRequestsException(TOO_MANY_REQUESTS_MESSAGE);
            }
        } catch (DataAccessException exception) {
            logger.warn("Giriş hız sınırı Redis erişim hatası nedeniyle uygulanamadı.", exception);
        }
    }

    public void checkArizaRateLimit(String email) {
        String key = ARIZA_KEY_PREFIX + email;

        try {
            Long attempts = redisTemplate.opsForValue().increment(key);
            if (Long.valueOf(1L).equals(attempts)) {
                redisTemplate.expire(key, Duration.ofSeconds(60));
            }
            if (attempts != null && attempts > 3) {
                throw new TooManyRequestsException(TOO_MANY_ARIZA_REQUESTS_MESSAGE);
            }
        } catch (DataAccessException exception) {
            logger.warn("Arıza talebi hız sınırı Redis erişim hatası nedeniyle uygulanamadı.", exception);
        }
    }
}
