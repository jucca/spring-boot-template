package com.example.app.support;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import com.example.domain.user.User;
import com.example.domain.user.UserId;
import com.example.domain.user.port.UserCache;

@TestConfiguration(proxyBeanMethods = false)
public class InMemoryUserCacheTestConfig {

    @Bean
    @Primary
    UserCache inMemoryUserCache() {
        return new InMemoryUserCache();
    }

    static final class InMemoryUserCache implements UserCache {
        private final Map<UserId, User> store = new ConcurrentHashMap<>();

        @Override
        public Optional<User> findById(UserId id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public void put(User user) {
            store.put(user.id(), user);
        }

        @Override
        public void evict(UserId id) {
            store.remove(id);
        }
    }
}
