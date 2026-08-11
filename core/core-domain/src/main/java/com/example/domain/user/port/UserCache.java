package com.example.domain.user.port;

import java.util.Optional;

import com.example.domain.user.User;
import com.example.domain.user.UserId;

public interface UserCache {

    Optional<User> findById(UserId id);

    void put(User user);

    void evict(UserId id);
}
