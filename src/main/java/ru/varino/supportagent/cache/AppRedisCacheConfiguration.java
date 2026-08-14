package ru.varino.supportagent.cache;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JdkSerializationRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.Map;

@Configuration
public class AppRedisCacheConfiguration {
    private static final Duration SCHEDULE_TTL = Duration.ofMinutes(10);
    private static final Duration AVAILABLE_SPORT_LESSONS_TTL = Duration.ofMinutes(1);
    private static final Duration SPORT_SIGNUP_CANDIDATES_TTL = Duration.ofMinutes(10);

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        JdkSerializationRedisSerializer valueSerializer = new JdkSerializationRedisSerializer();
        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(valueSerializer))
                .disableCachingNullValues();

        RedisCacheManager redisCacheManager = RedisCacheManager.builder(RedisCacheWriter.nonLockingRedisCacheWriter(connectionFactory))
                .cacheDefaults(defaults)
                .withInitialCacheConfigurations(Map.of(
                        "myitmo-schedule", defaults.entryTtl(SCHEDULE_TTL),
                        "myitmo-personal-sport-calendar", defaults.entryTtl(SCHEDULE_TTL),
                        "myitmo-available-sport-lessons", defaults.entryTtl(AVAILABLE_SPORT_LESSONS_TTL),
                        "sport-signup-candidates", defaults.entryTtl(SPORT_SIGNUP_CANDIDATES_TTL)
                ))
                .build();
        return new LoggingCacheManager(redisCacheManager);
    }
}
