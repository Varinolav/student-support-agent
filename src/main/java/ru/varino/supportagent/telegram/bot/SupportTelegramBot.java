package ru.varino.supportagent.telegram.bot;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Profile;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.objects.Update;
import ru.varino.supportagent.telegram.config.TelegramBotConfiguration;
import ru.varino.supportagent.telegram.handler.TelegramUpdateRouter;

@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class SupportTelegramBot implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {
    private final TelegramBotConfiguration.TelegramBotProperties properties;
    private final TelegramUpdateRouter updateRouter;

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
        try (MDC.MDCCloseable updateId = MDC.putCloseable("updateId", String.valueOf(update.getUpdateId()));
             MDC.MDCCloseable chatId = MDC.putCloseable("chatId", chatId(update));
             MDC.MDCCloseable eventType = MDC.putCloseable("eventType", eventType(update))) {
            log.info("Received Telegram update");
            updateRouter.route(update);
        }
    }

    private String chatId(Update update) {
        if (update.hasMessage() && update.getMessage() != null) {
            return String.valueOf(update.getMessage().getChatId());
        }
        if (update.hasCallbackQuery() && update.getCallbackQuery().getMessage() != null) {
            return String.valueOf(update.getCallbackQuery().getMessage().getChatId());
        }
        return "-";
    }

    private String eventType(Update update) {
        if (update.hasMessage()) {
            return "message";
        }
        if (update.hasCallbackQuery()) {
            return "callback";
        }
        return "other";
    }
}
