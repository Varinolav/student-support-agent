package ru.varino.supportagent.telegram.handler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.Update;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TelegramUpdateRouter {
    private final List<TelegramUpdateHandler> handlers;
    private final TelegramErrorHandler telegramErrorHandler;

    public void route(Update update) {
        try {
            handlers.stream()
                    .filter(handler -> handler.supports(update))
                    .findFirst()
                    .ifPresentOrElse(
                            handler -> {
                                log.info("Handling Telegram update with {}", handler.getClass().getSimpleName());
                                handler.handle(update);
                            },
                            () -> log.warn("No handler found for Telegram update")
                    );
        } catch (Exception exception) {
            telegramErrorHandler.handle(update, exception);
        }
    }
}
