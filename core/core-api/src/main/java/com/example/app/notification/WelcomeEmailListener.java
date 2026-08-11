package com.example.app.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import com.example.app.user.events.UserRegisteredEvent;

/**
 * Example listener illustrating the Modulith event flow. In a real system this would
 * enqueue a welcome email (e.g. via SendGrid, SES, or a Kafka topic the email worker
 * consumes). Failures here do NOT roll back user registration — Modulith stores the
 * publication so it can be retried after a crash.
 *
 * <p>{@link ApplicationModuleListener} is Modulith's transactional listener — it runs
 * in a new transaction after the publishing transaction commits, and registers the
 * publication in {@code event_publication} for resilience.
 */
@Component
class WelcomeEmailListener {

    private static final Logger log = LoggerFactory.getLogger(WelcomeEmailListener.class);

    @ApplicationModuleListener
    void onUserRegistered(UserRegisteredEvent event) {
        log.atInfo()
                .addKeyValue("userId", event.userId())
                .log("welcome email queued");
    }
}
