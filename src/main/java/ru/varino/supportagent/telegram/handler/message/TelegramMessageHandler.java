package ru.varino.supportagent.telegram.handler.message;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import ru.varino.supportagent.ai.assistant.ItmoAssistant;
import ru.varino.supportagent.telegram.handler.TelegramUpdateHandler;
import ru.varino.supportagent.telegram.sender.TelegramSender;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Slf4j
@Component
@Order(100)
@RequiredArgsConstructor
public class TelegramMessageHandler implements TelegramUpdateHandler {
    private static final ZoneId MOSCOW_TIME_ZONE = ZoneId.of("Europe/Moscow");

    private final ItmoAssistant itmoAssistant;
    private final TelegramSender telegramSender;

    @Override
    public boolean supports(Update update) {
        return update.hasMessage() && update.getMessage().hasText();
    }

    @Override
    public void handle(Update update) {
        Message message = update.getMessage();
        try {
            if ("/start".equals(message.getText())) {
                telegramSender.sendText(message.getChatId(), "Привет! Я помогу с расписанием ИТМО.");
                return;
            }

            String answer = itmoAssistant.chat(message.getChatId(), LocalDateTime.now(MOSCOW_TIME_ZONE), message.getText());
            telegramSender.sendText(message.getChatId(), answer);
        } catch (RuntimeException exception) {
            log.error("Unable to process a Telegram message from chat {}", message.getChatId(), exception);
        }
    }
}
