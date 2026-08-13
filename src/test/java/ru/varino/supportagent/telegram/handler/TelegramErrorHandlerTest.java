package ru.varino.supportagent.telegram.handler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import dev.langchain4j.guardrail.InputGuardrailException;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import ru.varino.supportagent.integration.myitmo.MyItmoUnavailableException;
import ru.varino.supportagent.telegram.sender.TelegramSender;
import ru.varino.supportagent.telegram.sender.TelegramDeliveryException;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TelegramErrorHandlerTest {
    private static final long CHAT_ID = 123L;
    private static final String ERROR_MESSAGE = "Не удалось обработать запрос. Попробуйте ещё раз.";
    private static final String MYITMO_UNAVAILABLE_MESSAGE = "Сервис ИТМО временно недоступен. Попробуйте позже.";
    private static final String GUARDRAIL_REJECTION_MESSAGE = "Я не могу обработать такой запрос. Сформулируйте вопрос про учёбу или сервисы ИТМО.";

    @Mock
    private TelegramSender telegramSender;

    @Mock
    private Update update;

    @Mock
    private Message message;

    private TelegramErrorHandler errorHandler;

    @BeforeEach
    void setUp() {
        errorHandler = new TelegramErrorHandler(telegramSender);
    }

    @Test
    void sendsSafeMessageForMessageUpdate() {
        when(update.hasMessage()).thenReturn(true);
        when(update.getMessage()).thenReturn(message);
        when(message.getChatId()).thenReturn(CHAT_ID);

        errorHandler.handle(update, new RuntimeException("internal details"));

        verify(telegramSender).sendText(CHAT_ID, ERROR_MESSAGE);
    }

    @Test
    void sendsMyItmoUnavailableMessageForMyItmoException() {
        when(update.hasMessage()).thenReturn(true);
        when(update.getMessage()).thenReturn(message);
        when(message.getChatId()).thenReturn(CHAT_ID);

        errorHandler.handle(update, new MyItmoUnavailableException("MyITMO unavailable", new RuntimeException()));

        verify(telegramSender).sendText(CHAT_ID, MYITMO_UNAVAILABLE_MESSAGE);
    }

    @Test
    void sendsSafeMessageWhenGuardrailRejectsInput() {
        when(update.hasMessage()).thenReturn(true);
        when(update.getMessage()).thenReturn(message);
        when(message.getChatId()).thenReturn(CHAT_ID);

        errorHandler.handle(update, new InputGuardrailException("Prompt injection attempt detected"));

        verify(telegramSender).sendText(CHAT_ID, GUARDRAIL_REJECTION_MESSAGE);
    }

    @Test
    void doesNotAttemptErrorReplyAfterTelegramDeliveryFailure() {
        errorHandler.handle(update, new TelegramDeliveryException("Telegram unavailable", new RuntimeException()));

        verify(telegramSender, never()).sendText(ArgumentMatchers.anyLong(), ArgumentMatchers.anyString());
    }

    @Test
    void sendsSafeMessageForCallbackUpdate() {
        CallbackQuery callback = org.mockito.Mockito.mock(CallbackQuery.class);
        when(update.hasMessage()).thenReturn(false);
        when(update.hasCallbackQuery()).thenReturn(true);
        when(update.getCallbackQuery()).thenReturn(callback);
        when(callback.getMessage()).thenReturn(message);
        when(message.getChatId()).thenReturn(CHAT_ID);

        errorHandler.handle(update, new RuntimeException());

        verify(telegramSender).sendText(CHAT_ID, ERROR_MESSAGE);
    }

    @Test
    void doesNotSendMessageWhenUpdateHasNoChat() {
        when(update.hasMessage()).thenReturn(false);
        when(update.hasCallbackQuery()).thenReturn(false);

        errorHandler.handle(update, new RuntimeException());

        verify(telegramSender, never()).sendText(ArgumentMatchers.anyLong(), ArgumentMatchers.anyString());
    }

    @Test
    void swallowsFailureWhileSendingErrorMessage() {
        when(update.hasMessage()).thenReturn(true);
        when(update.getMessage()).thenReturn(message);
        when(message.getChatId()).thenReturn(CHAT_ID);
        doThrow(new IllegalStateException("Telegram unavailable"))
                .when(telegramSender).sendText(CHAT_ID, ERROR_MESSAGE);

        errorHandler.handle(update, new RuntimeException());

        verify(telegramSender).sendText(CHAT_ID, ERROR_MESSAGE);
    }
}
