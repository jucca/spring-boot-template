package com.example.support.observability;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;

/**
 * The OpenTelemetry Logback appender is class-loaded by logback-spring.xml before the
 * Spring context is built, so we wire the SDK into it on ApplicationStarted (the
 * earliest point at which the OpenTelemetry bean is guaranteed to exist).
 */
@Component
@ConditionalOnClass(OpenTelemetryAppender.class)
class OpenTelemetryLogbackInitializer {

    private final OpenTelemetry openTelemetry;

    OpenTelemetryLogbackInitializer(OpenTelemetry openTelemetry) {
        this.openTelemetry = openTelemetry;
    }

    @EventListener(ApplicationStartedEvent.class)
    void install() {
        OpenTelemetryAppender.install(openTelemetry);
    }
}
