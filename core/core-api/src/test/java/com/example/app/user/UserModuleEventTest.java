package com.example.app.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.PublishedEvents;

import com.example.app.support.InMemoryUserCacheTestConfig;
import com.example.app.user.events.UserRegisteredEvent;
import com.example.domain.user.Email;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Modulith-scoped test for the user module. {@link ApplicationModuleTest} only
 * bootstraps THIS module (plus its declared dependencies); other modules are absent,
 * so this verifies the contract in isolation.
 *
 * <p>{@link PublishedEvents} is Modulith's test fixture for asserting which events
 * the system under test published. Use this instead of mocking the listener.
 */
@ApplicationModuleTest
@Import(InMemoryUserCacheTestConfig.class)
class UserModuleEventTest {

    @Autowired
    UserFacade users;

    @Test
    void registering_a_user_publishes_UserRegisteredEvent(PublishedEvents events) {
        users.register(new Email("alice@example.com"), "Alice");

        var matching = events.ofType(UserRegisteredEvent.class)
                .matching(e -> e.email().equals("alice@example.com"));

        assertThat(matching).hasSize(1);
    }
}
