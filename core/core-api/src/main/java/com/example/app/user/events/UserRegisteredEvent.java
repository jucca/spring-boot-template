package com.example.app.user.events;

import java.util.UUID;

/**
 * Emitted by the user module after a successful registration. Listeners run in their
 * own transaction *after* the registering transaction commits, so failures on the
 * listener side don't roll back user creation. Modulith persists each publication
 * via the event_publication table so a crashed listener can be retried.
 */
public record UserRegisteredEvent(UUID userId, String email) {
}
