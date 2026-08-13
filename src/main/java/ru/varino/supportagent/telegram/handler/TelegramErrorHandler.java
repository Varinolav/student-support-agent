package ru.varino.supportagent.telegram.handler;

import lombok.extern.slf4j.Slf4j;
import dev.langchain4j.guardrail.InputGuardrailException;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.Update;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import ru.varino.supportagent.integration.myitmo.MyItmoUnavailableException;
import ru.varino.supportagent.telegram.sender.TelegramSender;
import ru.varino.supportagent.telegram.sender.TelegramDeliveryException;

import java.util.Optional;

@Slf4j
@Component
public class TelegramErrorHandler {
    private static final String ERROR_MESSAGE = "Не удалось обработать запрос. Попробуйте ещё раз.";
    private static final String MYITMO_UNAVAILABLE_MESSAGE = "Сервис ИТМО временно недоступен. Попробуйте позже.";
    private static final String GUARDRAIL_REJECTION_MESSAGE = "Я не могу обработать такой запрос. Сформулируйте вопрос про учёбу или сервисы ИТМО.";

    private final TelegramSender telegramSender;

    public TelegramErrorHandler(TelegramSender telegramSender) {
        this.telegramSender = telegramSender;
    }

    public void handle(Update update, Exception exception) {
        log.error("Unable to process Telegram update", exception);
        if (hasCause(exception, TelegramDeliveryException.class)) {
            log.warn("Skipping error reply because Telegram delivery has already failed");
            return;
        }

        String errorMessage = errorMessage(exception);
        chatId(update).ifPresent(chatId -> sendErrorMessage(chatId, errorMessage));
    }

    private String errorMessage(Exception exception) {
        if (hasCause(exception, InputGuardrailException.class)) {
            return GUARDRAIL_REJECTION_MESSAGE;
        }
        if (hasCause(exception, MyItmoUnavailableException.class)
                || hasCause(exception, CallNotPermittedException.class)) {
            return MYITMO_UNAVAILABLE_MESSAGE;
        }
        return ERROR_MESSAGE;
    }

    private void sendErrorMessage(long chatId, String errorMessage) {
        try {
            telegramSender.sendText(chatId, errorMessage);
        } catch (Exception exception) {
            log.error("Unable to send an error message to Telegram chat {}", chatId, exception);
        }
    }

    private boolean hasCause(Throwable exception, Class<? extends Throwable> expectedType) {
        Throwable current = exception;
        while (current != null) {
            if (expectedType.isInstance(current)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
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
