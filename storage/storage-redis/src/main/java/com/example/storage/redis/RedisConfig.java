package com.example.storage.redis;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import tools.jackson.databind.ObjectMapper;

@AutoConfiguration
@ComponentScan("com.example.storage.redis")
public class RedisConfig {

    @Bean
    public RedisTemplate<String, CachedUser> redisTemplate(
            RedisConnectionFactory cf, ObjectMapper objectMapper) {
        RedisTemplate<String, CachedUser> tpl = new RedisTemplate<>();
        tpl.setConnectionFactory(cf);
        tpl.setKeySerializer(new StringRedisSerializer());
        tpl.setHashKeySerializer(new StringRedisSerializer());
        JacksonJsonRedisSerializer<CachedUser> json =
                new JacksonJsonRedisSerializer<>(objectMapper, CachedUser.class);
        tpl.setValueSerializer(json);
        tpl.setHashValueSerializer(json);
        return tpl;
    }
}
