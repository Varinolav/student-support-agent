package ru.varino.supportagent.telegram.handler.callback;

import com.google.zxing.WriterException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import ru.varino.supportagent.integration.myitmo.pass.QrCodeImageService;
import ru.varino.supportagent.telegram.handler.TelegramUpdateHandler;
import ru.varino.supportagent.telegram.sender.TelegramSender;

import java.io.IOException;

@Slf4j
@Component
@Order(10)
@RequiredArgsConstructor
public class QrPassCallbackHandler implements TelegramUpdateHandler {
    public static final String CALLBACK_DATA = "request_qr_pass";

    private final QrCodeImageService qrCodeImageService;
    private final TelegramSender telegramSender;

    @Override
    public boolean supports(Update update) {
        return update.hasCallbackQuery()
                && CALLBACK_DATA.equals(update.getCallbackQuery().getData())
                && update.getCallbackQuery().getMessage() != null;
    }

    @Override
    public void handle(Update update) {
        CallbackQuery callback = update.getCallbackQuery();
        long chatId = callback.getMessage().getChatId();
        try {
            telegramSender.answerCallback(callback.getId());
            telegramSender.sendPhoto(chatId, qrCodeImageService.getFreshQrPng(), "itmo-pass.png", "Актуальный QR-пропуск");
        } catch (IOException | WriterException exception) {
            log.error("Unable to generate a QR pass for Telegram chat {}", chatId, exception);
            telegramSender.sendText(chatId, "Не удалось получить QR-пропуск. Попробуйте ещё раз.");
        } catch (TelegramApiException exception) {
            log.error("Unable to send a QR pass to Telegram chat {}", chatId, exception);
        }
    }
}
