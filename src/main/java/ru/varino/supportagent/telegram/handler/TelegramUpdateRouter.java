package ru.varino.supportagent.telegram.handler;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.Update;

import java.util.List;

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
                    .ifPresent(handler -> handler.handle(update));
        } catch (Exception exception) {
            telegramErrorHandler.handle(update, exception);
        }
    }
}
