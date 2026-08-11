/**
 * Named interface exposing the user module's events. Other modules may depend on
 * {@code user::events} (declared via {@code @ApplicationModule(allowedDependencies)})
 * without being able to reach into the rest of the user module.
 */
@org.springframework.modulith.NamedInterface("events")
package com.example.app.user.events;
