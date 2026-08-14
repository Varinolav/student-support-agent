package ru.varino.supportagent.telegram.sender;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;
import ru.varino.supportagent.telegram.handler.callback.QrPassCallbackHandler;
import ru.varino.supportagent.telegram.handler.callback.SportSignupCallbackHandler;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class TelegramSender {
    private static final String EMPTY_RESPONSE_TEXT = "Не удалось подготовить ответ. Попробуйте ещё раз.";

    private final TelegramClient telegramClient;

    public void sendText(long chatId, String text) {
        String messageText = text == null || text.isBlank() ? EMPTY_RESPONSE_TEXT : text;
        try {
            telegramClient.execute(SendMessage.builder()
                    .chatId(chatId)
                    .text(messageText)
                    .replyMarkup(qrPassButton())
                    .build());
            log.debug("Sent Telegram text message");
        } catch (TelegramApiException exception) {
            throw new TelegramDeliveryException("Unable to send a Telegram message", exception);
        }
    }

    public void sendPhoto(long chatId, byte[] png, String fileName, String caption) {
        try {
            telegramClient.execute(SendPhoto.builder()
                    .chatId(chatId)
                    .photo(new InputFile(new ByteArrayInputStream(png), fileName))
                    .caption(caption)
                    .build());
            log.debug("Sent Telegram photo {}", fileName);
        } catch (TelegramApiException exception) {
            throw new TelegramDeliveryException("Unable to send a Telegram photo", exception);
        }
    }

    public void sendSportSignupConfirmation(long chatId, UUID signupId, String text) {
        try {
            telegramClient.execute(SendMessage.builder()
                    .chatId(chatId)
                    .text(text)
                    .replyMarkup(sportSignupButtons(signupId))
                    .build());
        } catch (TelegramApiException exception) {
            throw new TelegramDeliveryException("Unable to send a sport signup confirmation", exception);
        }
    }

    public void answerCallback(String callbackId) {
        try {
            telegramClient.execute(AnswerCallbackQuery.builder().callbackQueryId(callbackId).build());
        } catch (TelegramApiException exception) {
            throw new TelegramDeliveryException("Unable to answer a Telegram callback", exception);
        }
    }

    private InlineKeyboardMarkup qrPassButton() {
        InlineKeyboardButton button = InlineKeyboardButton.builder()
                .text("Показать QR-пропуск")
                .callbackData(QrPassCallbackHandler.CALLBACK_DATA)
                .build();
        return InlineKeyboardMarkup.builder().keyboard(List.of(new InlineKeyboardRow(button))).build();
    }

    private InlineKeyboardMarkup sportSignupButtons(UUID signupId) {
        InlineKeyboardButton confirm = InlineKeyboardButton.builder()
                .text("Подтвердить")
                .callbackData(SportSignupCallbackHandler.confirmCallbackData(signupId))
                .build();
        InlineKeyboardButton cancel = InlineKeyboardButton.builder()
                .text("Отменить")
                .callbackData(SportSignupCallbackHandler.cancelCallbackData(signupId))
                .build();
        return InlineKeyboardMarkup.builder()
                .keyboard(List.of(new InlineKeyboardRow(confirm, cancel)))
                .build();
    }
}
