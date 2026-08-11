/**
 * User application module. Public API exposed via {@link UserFacade}.
 * Cross-module communication should go through events under {@code events/} subpackage.
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "User",
        allowedDependencies = {}
)
package com.example.app.user;
