package com.example.storage.jpa.user;

import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import com.example.domain.user.DuplicateEmailException;
import com.example.domain.user.Email;
import com.example.domain.user.User;
import com.example.domain.user.UserId;
import com.example.domain.user.port.UserRepository;

@Repository
class UserRepositoryAdapter implements UserRepository {

    private final UserJpaRepository delegate;

    UserRepositoryAdapter(UserJpaRepository delegate) {
        this.delegate = delegate;
    }

    @Override
    public User save(User user) {
        try {
            UserEntity saved = delegate.save(UserEntity.fromDomain(user));
            return saved.toDomain();
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateEmailException(user.email());
        }
    }

    @Override
    public Optional<User> findById(UserId id) {
        return delegate.findById(id.value()).map(UserEntity::toDomain);
    }

    @Override
    public boolean existsByEmail(Email email) {
        return delegate.existsByEmail(email.value());
    }
}
