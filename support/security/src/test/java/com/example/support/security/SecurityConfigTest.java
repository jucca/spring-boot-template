package com.example.support.security;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigTest {

    private final WebApplicationContextRunner runner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    SecurityAutoConfiguration.class,
                    ServletWebSecurityAutoConfiguration.class,
                    OAuth2ResourceServerAutoConfiguration.class,
                    SecurityConfig.class));

    @Test
    void local_profile_without_issuer_permits_all() {
        runner.withPropertyValues("spring.profiles.active=local")
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    assertThat(ctx).hasSingleBean(SecurityFilterChain.class);
                });
    }

    @Test
    void local_profile_with_empty_issuer_permits_all() {
        runner.withPropertyValues(
                        "spring.profiles.active=local",
                        "spring.security.oauth2.resourceserver.jwt.issuer-uri=")
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    assertThat(ctx).hasSingleBean(SecurityFilterChain.class);
                });
    }

    @Test
    void local_combined_with_prod_without_issuer_fails_closed() {
        runner.withPropertyValues("spring.profiles.active=local,prod")
                .run(ctx -> assertThat(ctx)
                        .hasFailed()
                        .getFailure()
                        .hasRootCauseInstanceOf(IllegalStateException.class)
                        .rootCause()
                        .hasMessageContaining("issuer-uri"));
    }

    @Test
    void non_local_profile_without_issuer_fails_closed() {
        runner.withPropertyValues("spring.profiles.active=dev")
                .run(ctx -> assertThat(ctx)
                        .hasFailed()
                        .getFailure()
                        .hasRootCauseInstanceOf(IllegalStateException.class)
                        .rootCause()
                        .hasMessageContaining("issuer-uri"));
    }

    @Test
    void non_local_profile_with_blank_issuer_fails_closed() {
        runner.withPropertyValues(
                        "spring.profiles.active=prod",
                        "spring.security.oauth2.resourceserver.jwt.issuer-uri=   ")
                .run(ctx -> assertThat(ctx)
                        .hasFailed()
                        .getFailure()
                        .hasRootCauseInstanceOf(IllegalStateException.class)
                        .rootCause()
                        .hasMessageContaining("issuer-uri"));
    }

    @Test
    void issuer_uri_enables_jwt_security_on_non_local_profile() {
        runner.withUserConfiguration(StubJwtDecoderConfig.class)
                .withPropertyValues(
                        "spring.profiles.active=prod",
                        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://auth.example.com/")
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    assertThat(ctx).hasSingleBean(SecurityFilterChain.class);
                });
    }

    @Configuration
    static class StubJwtDecoderConfig {
        @Bean
        JwtDecoder jwtDecoder() {
            return token -> Jwt.withTokenValue(token)
                    .header("alg", "none")
                    .subject("test")
                    .build();
        }
    }
}
