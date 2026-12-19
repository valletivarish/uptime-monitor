package com.varish.uptime.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.varish.uptime.statuspage.StatusPage;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class AppConfig {

    // Shared by checks and webhook alerts. The per-request timeout is set on each HttpRequest.
    @Bean
    public HttpClient httpClient() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    // Checks spend nearly all their time waiting on the network, so one cheap virtual thread
    // per check is simpler than sizing a thread pool.
    @Bean(destroyMethod = "close")
    public ExecutorService checkExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    // Store the status page as plain JSON in Redis (instead of Java serialization) with a 30s TTL.
    @Bean
    public RedisCacheManagerBuilderCustomizer statusPageCache(ObjectMapper objectMapper) {
        var serializer = new Jackson2JsonRedisSerializer<>(objectMapper, StatusPage.class);
        return builder -> builder.withCacheConfiguration(StatusPage.CACHE,
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofSeconds(30))
                        .serializeValuesWith(SerializationPair.fromSerializer(serializer)));
    }
}
