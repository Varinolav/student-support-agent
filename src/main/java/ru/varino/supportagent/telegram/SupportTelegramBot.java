package ru.varino.supportagent.telegram;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;
import ru.varino.supportagent.ai.ScheduleAssistant;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Slf4j
@Component
@RequiredArgsConstructor
public class SupportTelegramBot implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {
    private static final ZoneId MOSCOW_TIME_ZONE = ZoneId.of("Europe/Moscow");

    private final TelegramBotConfiguration.TelegramBotProperties properties;
    private final ScheduleAssistant scheduleAssistant;
    private final TelegramClient telegramClient;

    @Override
    public String getBotToken() {
        return properties.token();
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        return this;
    }

    @Override
    public void consume(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }

        try {
            String answer = scheduleAssistant.chat(LocalDateTime.now(MOSCOW_TIME_ZONE), update.getMessage().getText());
            SendMessage message = SendMessage.builder()
                    .chatId(update.getMessage().getChatId())
                    .text(answer)
                    .build();
            telegramClient.execute(message);
        } catch (TelegramApiException exception) {
            log.error("Unable to send a response to Telegram chat {}", update.getMessage().getChatId(), exception);
        } catch (RuntimeException exception) {
            log.error("Unable to process a Telegram message from chat {}", update.getMessage().getChatId(), exception);
        }
    }
}
