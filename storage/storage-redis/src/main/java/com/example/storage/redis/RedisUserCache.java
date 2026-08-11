package com.example.storage.redis;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import com.example.domain.user.Email;
import com.example.domain.user.User;
import com.example.domain.user.UserId;
import com.example.domain.user.port.UserCache;

@Component
class RedisUserCache implements UserCache {

    private static final String KEY_PREFIX = "user:";
    private static final long TTL_HOURS = 1;

    private final RedisTemplate<String, CachedUser> redis;

    RedisUserCache(RedisTemplate<String, CachedUser> redis) {
        this.redis = redis;
    }

    @Override
    public Optional<User> findById(UserId id) {
        CachedUser cached = redis.opsForValue().get(key(id));
        if (cached == null) {
            return Optional.empty();
        }
        return Optional.of(toDomain(cached));
    }

    @Override
    public void put(User user) {
        redis.opsForValue().set(key(user.id()), fromDomain(user), TTL_HOURS, TimeUnit.HOURS);
    }

    @Override
    public void evict(UserId id) {
        redis.delete(key(id));
    }

    private static String key(UserId id) {
        return KEY_PREFIX + id.value();
    }

    private static CachedUser fromDomain(User user) {
        return new CachedUser(
                user.id().value(),
                user.email().value(),
                user.displayName(),
                user.createdAt());
    }

    private static User toDomain(CachedUser cached) {
        return User.rehydrate(
                new UserId(cached.id()),
                new Email(cached.email()),
                cached.displayName(),
                cached.createdAt());
    }
}
