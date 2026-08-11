package com.example.storage.jpa.user;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

import com.example.domain.user.Email;
import com.example.domain.user.User;
import com.example.domain.user.UserId;

@Entity
@Table(name = "users")
class UserEntity {

    @Id
    @Column(name = "id", columnDefinition = "uuid")
    private UUID id;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected UserEntity() {}

    static UserEntity fromDomain(User user) {
        UserEntity entity = new UserEntity();
        entity.id = user.id().value();
        entity.email = user.email().value();
        entity.displayName = user.displayName();
        entity.createdAt = user.createdAt();
        return entity;
    }

    User toDomain() {
        return User.rehydrate(new UserId(id), new Email(email), displayName, createdAt);
    }
}
