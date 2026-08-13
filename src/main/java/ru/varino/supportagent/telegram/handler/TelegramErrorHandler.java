package ru.varino.supportagent.telegram.handler;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.Update;
import ru.varino.supportagent.telegram.sender.TelegramSender;

import java.util.Optional;

@Slf4j
@Component
public class TelegramErrorHandler {
    private static final String ERROR_MESSAGE = "Не удалось обработать запрос. Попробуйте ещё раз.";

    private final TelegramSender telegramSender;

    public TelegramErrorHandler(TelegramSender telegramSender) {
        this.telegramSender = telegramSender;
    }

    public void handle(Update update, Exception exception) {
        log.error("Unable to process Telegram update", exception);
        chatId(update).ifPresent(this::sendErrorMessage);
    }

    private void sendErrorMessage(long chatId) {
        try {
            telegramSender.sendText(chatId, ERROR_MESSAGE);
        } catch (Exception exception) {
            log.error("Unable to send an error message to Telegram chat {}", chatId, exception);
        }
    }

    private Optional<Long> chatId(Update update) {
        if (update.hasMessage() && update.getMessage() != null) {
            return Optional.ofNullable(update.getMessage().getChatId());
        }
        if (update.hasCallbackQuery() && update.getCallbackQuery().getMessage() != null) {
            return Optional.ofNullable(update.getCallbackQuery().getMessage().getChatId());
        }
        return Optional.empty();
    }
}
