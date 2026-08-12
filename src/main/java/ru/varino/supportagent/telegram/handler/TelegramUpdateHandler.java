package ru.varino.supportagent.telegram.handler;

import org.telegram.telegrambots.meta.api.objects.Update;

public interface TelegramUpdateHandler {
    boolean supports(Update update);

    void handle(Update update);
}
