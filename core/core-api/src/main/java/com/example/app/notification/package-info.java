/**
 * Notification application module. Reacts to events from other modules (currently
 * just {@code user::events}). Never called directly by anyone — pure event-driven.
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Notification",
        allowedDependencies = { "user::events" })
package com.example.app.notification;
