package com.example.support.observability;

import jakarta.annotation.PostConstruct;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.task.SimpleAsyncTaskExecutorCustomizer;
import org.springframework.boot.task.ThreadPoolTaskExecutorCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.core.task.support.ContextPropagatingTaskDecorator;
import org.springframework.scheduling.annotation.EnableAsync;

import io.micrometer.context.ContextRegistry;

/**
 * Propagates ThreadLocal context (MDC, OTel trace context, current Modulith module,
 * etc.) across {@code @Async}, {@link java.util.concurrent.CompletableFuture}, and
 * any other code that submits work through Spring Boot's auto-configured executors.
 *
 * <p>Why two customizers: Spring Boot picks the executor type at runtime based on
 * {@code spring.threads.virtual.enabled}. Virtual-thread mode uses
 * {@code SimpleAsyncTaskExecutor}; platform-thread mode uses
 * {@code ThreadPoolTaskExecutor}. We attach the same decorator to both so the choice
 * doesn't affect log/trace correlation.
 *
 * <p>{@link ContextPropagatingTaskDecorator} (Spring 6.1+) uses the Micrometer
 * Context Propagation library to capture a snapshot of all registered ThreadLocal
 * accessors in the submitting thread, then restore them in the executing thread.
 * For arbitrary MDC entries (not just OTel-managed ones) the SLF4J accessor must be
 * registered explicitly — see {@link #registerMdcAccessor()}.
 *
 * <p>{@code @EnableAsync} is enabled here so {@code @Async} annotations on bean
 * methods take effect without each app having to declare it.
 */
@AutoConfiguration
@EnableAsync
public class AsyncContextPropagationConfig {

    @PostConstruct
    void registerMdcAccessor() {
        ContextRegistry.getInstance().registerThreadLocalAccessor(new MdcThreadLocalAccessor());
    }

    @Bean
    ThreadPoolTaskExecutorCustomizer threadPoolContextPropagation() {
        return executor -> executor.setTaskDecorator(new ContextPropagatingTaskDecorator());
    }

    @Bean
    SimpleAsyncTaskExecutorCustomizer simpleAsyncContextPropagation() {
        return executor -> executor.setTaskDecorator(new ContextPropagatingTaskDecorator());
    }
}
