package ru.varino.supportagent.telegram.handler.message;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import ru.varino.supportagent.ai.assistant.ItmoAssistant;
import ru.varino.supportagent.telegram.sender.TelegramSender;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TelegramMessageHandlerTest {
    private static final long CHAT_ID = 123L;

    @Mock
    private ItmoAssistant itmoAssistant;

    @Mock
    private TelegramSender telegramSender;

    @Mock
    private Update update;

    @Mock
    private Message message;

    private TelegramMessageHandler handler;

    @BeforeEach
    void setUp() {
        handler = new TelegramMessageHandler(itmoAssistant, telegramSender);
    }

    @Test
    void supportsOnlyTextMessages() {
        when(update.hasMessage()).thenReturn(true);
        when(update.getMessage()).thenReturn(message);
        when(message.hasText()).thenReturn(true);

        assertTrue(handler.supports(update));
    }

    @Test
    void sendsGreetingForStartCommandWithoutCallingLlm() {
        stubMessage("/start");

        handler.handle(update);

        verify(telegramSender).sendText(CHAT_ID, "Привет! Я помогу с расписанием ИТМО.");
        verify(itmoAssistant, never()).chat(any(), any(), any());
    }

    @Test
    void sendsLlmAnswerForRegularMessage() {
        stubMessage("Что у меня завтра?");
        when(itmoAssistant.chat(eq(CHAT_ID), any(LocalDateTime.class), eq("Что у меня завтра?")))
                .thenReturn("Завтра две пары");

        handler.handle(update);

        verify(itmoAssistant).chat(eq(CHAT_ID), any(LocalDateTime.class), eq("Что у меня завтра?"));
        verify(telegramSender).sendText(CHAT_ID, "Завтра две пары");
    }

    @Test
    void propagatesLlmFailureToCentralErrorHandlingLayer() {
        stubMessage("Расписание");
        when(itmoAssistant.chat(eq(CHAT_ID), any(LocalDateTime.class), eq("Расписание")))
                .thenThrow(new IllegalStateException("Ollama unavailable"));

        assertThrows(IllegalStateException.class, () -> handler.handle(update));

        verify(telegramSender, never()).sendText(eq(CHAT_ID), any());
    }

    private void stubMessage(String text) {
        when(update.getMessage()).thenReturn(message);
        when(message.getChatId()).thenReturn(CHAT_ID);
        when(message.getText()).thenReturn(text);
    }
}
