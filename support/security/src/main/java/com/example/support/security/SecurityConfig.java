package com.example.support.security;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Stateless API security.
 *
 * <ul>
 *   <li>{@code local} profile without {@code issuer-uri} → all requests permitted (no IdP needed).</li>
 *   <li>Non-blank {@code issuer-uri} → JWT resource-server protection (any profile).</li>
 *   <li>Non-{@code local} profile without {@code issuer-uri} → fail closed at startup.</li>
 * </ul>
 *
 * Replace or extend in the application module for session login, OAuth2 client, etc.
 */
@AutoConfiguration
public class SecurityConfig {

    private static final String ISSUER_URI =
            "spring.security.oauth2.resourceserver.jwt.issuer-uri";
    private static final String ISSUER_NON_BLANK =
            "!'${spring.security.oauth2.resourceserver.jwt.issuer-uri:}'.trim().isEmpty()";
    private static final String ISSUER_BLANK =
            "'${spring.security.oauth2.resourceserver.jwt.issuer-uri:}'.trim().isEmpty()";
    private static final String ISSUER_MISSING =
            "spring.security.oauth2.resourceserver.jwt.issuer-uri (or JWT_ISSUER_URI) must be set "
                    + "when the active profile is not 'local'. Example: "
                    + "https://<tenant>.auth0.com/ or http://localhost:8081/realms/<realm>";

    @Configuration
    @ConditionalOnExpression(ISSUER_NON_BLANK)
    static class JwtSecurity {
        @Bean
        @ConditionalOnMissingBean(SecurityFilterChain.class)
        SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
            http
                    .csrf(AbstractHttpConfigurer::disable)
                    .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers("/actuator/health/**", "/actuator/info")
                            .permitAll()
                            .anyRequest().authenticated()
                    )
                    .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> {}));
            return http.build();
        }
    }

    @Configuration
    @Profile("local & !(dev | stg | prod)")
    @ConditionalOnExpression(ISSUER_BLANK)
    static class OpenSecurity {
        @Bean
        @ConditionalOnMissingBean(SecurityFilterChain.class)
        SecurityFilterChain openSecurity(HttpSecurity http) throws Exception {
            http
                    .csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
            return http.build();
        }
    }

    @Configuration
    @Profile("!local | dev | stg | prod")
    @ConditionalOnExpression(ISSUER_BLANK)
    static class FailClosed {
        FailClosed() {
            throw new IllegalStateException(ISSUER_MISSING);
        }
    }
}
