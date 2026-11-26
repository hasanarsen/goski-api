package com.goski.api.config;

import com.goski.api.dto.response.DuyuruResponse;
import com.goski.api.dto.response.TarifeResponse;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DefaultTyping;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import tools.jackson.databind.module.SimpleModule;

@Configuration
@EnableCaching
public class RedisCacheConfig {

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory redisConnectionFactory) {
        var typeValidator = BasicPolymorphicTypeValidator.builder()
                .allowIfSubType("java.util.")
                .allowIfSubType("java.time.")
                .allowIfSubType("com.goski.api.dto.response.")
                .allowIfSubType("com.goski.api.entity.enums.")
                .build();
        SimpleModule offsetDateTimeModule = new SimpleModule()
                .addSerializer(OffsetDateTime.class, new OffsetDateTimeSerializer())
                .addDeserializer(OffsetDateTime.class, new OffsetDateTimeDeserializer());
        ObjectMapper objectMapperWithJavaTime = JsonMapper.builder()
                .addModule(offsetDateTimeModule)
                .build();
        ObjectMapper genericObjectMapper = JsonMapper.builder()
                .addModule(offsetDateTimeModule)
                .activateDefaultTyping(typeValidator, DefaultTyping.NON_FINAL_AND_RECORDS)
                .build();
        var valueSerializer = new GenericJacksonJsonRedisSerializer(genericObjectMapper);
        RedisCacheConfiguration cacheConfiguration = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .disableCachingNullValues()
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(valueSerializer));

        return RedisCacheManager.builder(redisConnectionFactory)
                .cacheDefaults(cacheConfiguration)
                .withCacheConfiguration(
                        "duyurular",
                        cacheConfiguration.serializeValuesWith(RedisSerializationContext.SerializationPair
                                .fromSerializer(jsonSerializer(objectMapperWithJavaTime, DuyuruResponse.class)))
                )
                .withCacheConfiguration(
                        "tarifeler",
                        cacheConfiguration.serializeValuesWith(RedisSerializationContext.SerializationPair
                                .fromSerializer(jsonSerializer(objectMapperWithJavaTime, TarifeResponse.class)))
                )
                .build();
    }

    private <T> JacksonJsonRedisSerializer<List<T>> jsonSerializer(
            ObjectMapper objectMapper,
            Class<T> responseType
    ) {
        return new JacksonJsonRedisSerializer<>(
                objectMapper,
                objectMapper.getTypeFactory().constructCollectionType(List.class, responseType)
        );
    }

    private static class OffsetDateTimeSerializer extends ValueSerializer<OffsetDateTime> {

        @Override
        public void serialize(
                OffsetDateTime value,
                JsonGenerator generator,
                SerializationContext context
        ) throws JacksonException {
            generator.writeString(value.toString());
        }
    }

    private static class OffsetDateTimeDeserializer extends ValueDeserializer<OffsetDateTime> {

        @Override
        public OffsetDateTime deserialize(
                JsonParser parser,
                DeserializationContext context
        ) throws JacksonException {
            return OffsetDateTime.parse(parser.getString());
        }
    }
}
