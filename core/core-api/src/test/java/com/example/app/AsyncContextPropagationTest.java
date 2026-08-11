package com.example.app;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Asserts the wiring in {@link com.example.support.observability.AsyncContextPropagationConfig}
 * — MDC entries set in the submitting thread are visible in the executor thread.
 *
 * <p>If this test breaks, check: (1) that {@code spring-boot-starter-opentelemetry}
 * is still on the classpath (it ships Micrometer Context Propagation accessors), or
 * (2) that someone hasn't replaced the auto-configured {@code applicationTaskExecutor}
 * with a custom bean that skips the customizer.
 */
@SpringBootTest
class AsyncContextPropagationTest {

    @Autowired
    Executor applicationTaskExecutor;

    @AfterEach
    void cleanMdc() {
        MDC.clear();
    }

    @Test
    void mdc_entries_propagate_into_the_executor_thread() throws Exception {
        MDC.put("requestId", "req-42");
        MDC.put("module", "user");

        CompletableFuture<String> future = CompletableFuture.supplyAsync(
                () -> MDC.get("requestId") + "/" + MDC.get("module"),
                applicationTaskExecutor);

        assertThat(future.get(3, TimeUnit.SECONDS)).isEqualTo("req-42/user");
    }
}
