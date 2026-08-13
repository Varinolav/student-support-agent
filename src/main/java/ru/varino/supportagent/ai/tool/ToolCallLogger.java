package ru.varino.supportagent.ai.tool;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ToolCallLogger {

    public <T, E extends Throwable> T execute(String toolName, String arguments, ThrowingSupplier<T, E> action) throws E {
        long startedAt = System.nanoTime();
        log.info("AI tool started: {} ({})", toolName, arguments);
        try {
            T result = action.get();
            log.info("AI tool completed: {} in {} ms", toolName, elapsedMillis(startedAt));
            return result;
        } catch (Throwable exception) {
            log.warn("AI tool failed: {} in {} ms: {}", toolName, elapsedMillis(startedAt), exception.getClass().getSimpleName());
            ToolCallLogger.<E>rethrow(exception);
            throw new IllegalStateException("Unreachable code");
        }
    }

    private long elapsedMillis(long startedAt) {
        return (System.nanoTime() - startedAt) / 1_000_000;
    }

    @SuppressWarnings("unchecked")
    private static <E extends Throwable> void rethrow(Throwable exception) throws E {
        throw (E) exception;
    }

    @FunctionalInterface
    public interface ThrowingSupplier<T, E extends Throwable> {
        T get() throws E;
    }
}
