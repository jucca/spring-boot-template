package com.example.app;

import java.util.ArrayDeque;
import java.util.Deque;

import org.slf4j.MDC;
import org.springframework.modulith.observability.support.ModulithContext;
import org.springframework.stereotype.Component;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;

/**
 * Copies the current Modulith module name into MDC under the {@code module} key for
 * the duration of a cross-module Observation. The OTel Logback appender exports MDC
 * as log attributes, making logs filterable in Loki by
 * {@code {service_name="spring-boot-template"} | module="user"}.
 *
 * <p>Lives next to {@code Application.java} (not in a domain sub-package) so Modulith
 * doesn't treat it as a business module. Tied to {@code spring-modulith-observability},
 * which is why this is in {@code core-api} rather than the generic
 * {@code support/observability} module.
 *
 * <p>Uses a thread-local stack so nested module calls (e.g. {@code order} → {@code payment})
 * restore the parent module name on exit.
 *
 * <p><b>Implementation note</b>: at {@code onStart} time the Modulith Observation's
 * KeyValues are empty (the convention populates them lazily). We therefore read the
 * module identifier directly from {@link ModulithContext}. That class lives under a
 * {@code .support} sub-package which means Modulith may rename it in a future minor
 * release — if you upgrade and this breaks, look for the renamed type.
 */
@Component
class ModuleNameMdcPropagator implements ObservationHandler<ModulithContext> {

    private static final String MDC_KEY = "module";
    private static final ThreadLocal<Deque<String>> STACK = ThreadLocal.withInitial(ArrayDeque::new);

    @Override
    public boolean supportsContext(Observation.Context context) {
        return context instanceof ModulithContext;
    }

    @Override
    public void onStart(ModulithContext context) {
        String module = moduleIdentifier(context);
        if (module == null) {
            return;
        }
        STACK.get().push(module);
        MDC.put(MDC_KEY, module);
    }

    @Override
    public void onStop(ModulithContext context) {
        Deque<String> stack = STACK.get();
        if (stack.isEmpty()) {
            return;
        }
        stack.pop();
        if (stack.isEmpty()) {
            MDC.remove(MDC_KEY);
        } else {
            MDC.put(MDC_KEY, stack.peek());
        }
    }

    private static String moduleIdentifier(ModulithContext context) {
        if (context.getModule() == null || context.getModule().getIdentifier() == null) {
            return null;
        }
        return context.getModule().getIdentifier().toString();
    }
}
