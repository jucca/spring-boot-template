package com.example.support.observability;

import java.util.Map;

import org.slf4j.MDC;

import io.micrometer.context.ThreadLocalAccessor;

/**
 * Bridges SLF4J's MDC into Micrometer Context Propagation, so arbitrary MDC entries
 * (not just trace-related ones) flow across {@code @Async}, CompletableFuture,
 * Reactor schedulers, etc. via {@link org.springframework.core.task.support.ContextPropagatingTaskDecorator}.
 *
 * <p>Registered with the global {@code ContextRegistry} by
 * {@link AsyncContextPropagationConfig}. No other code references this class
 * directly.
 */
final class MdcThreadLocalAccessor implements ThreadLocalAccessor<Map<String, String>> {

    static final String KEY = "mdc";

    @Override
    public Object key() {
        return KEY;
    }

    @Override
    public Map<String, String> getValue() {
        return MDC.getCopyOfContextMap();
    }

    @Override
    public void setValue(Map<String, String> value) {
        if (value == null || value.isEmpty()) {
            MDC.clear();
        } else {
            MDC.setContextMap(value);
        }
    }

    @Override
    public void setValue() {
        MDC.clear();
    }
}
