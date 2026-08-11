package com.example.domain.user.port;

import java.util.Optional;

import com.example.domain.user.Email;
import com.example.domain.user.User;
import com.example.domain.user.UserId;

public interface UserRepository {

    User save(User user);

    Optional<User> findById(UserId id);

    boolean existsByEmail(Email email);
}
