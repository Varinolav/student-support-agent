package ru.varino.supportagent.telegram.sender;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.generics.TelegramClient;
import ru.varino.supportagent.telegram.handler.callback.SportSignupCallbackHandler;

@ExtendWith(MockitoExtension.class)
class TelegramSenderTest {

    private static final long CHAT_ID = 123L;

    @Mock
    private TelegramClient telegramClient;

    @Test
    void sendsConfirmAndCancelButtonsForSignup() throws Exception {
        TelegramSender telegramSender = new TelegramSender(telegramClient);
        UUID signupId = UUID.randomUUID();
        String text = "Подтвердите запись на спортивное занятие:\nЙога";

        telegramSender.sendSportSignupConfirmation(CHAT_ID, signupId, text);

        ArgumentCaptor<SendMessage> captor = ArgumentCaptor.forClass(SendMessage.class);
        verify(telegramClient).execute(captor.capture());
        SendMessage message = captor.getValue();
        assertEquals(text, message.getText());
        InlineKeyboardMarkup keyboard = (InlineKeyboardMarkup) message.getReplyMarkup();
        InlineKeyboardButton confirm = keyboard.getKeyboard().get(0).get(0);
        InlineKeyboardButton cancel = keyboard.getKeyboard().get(0).get(1);
        assertEquals("Подтвердить", confirm.getText());
        assertEquals(SportSignupCallbackHandler.confirmCallbackData(signupId), confirm.getCallbackData());
        assertEquals("Отменить", cancel.getText());
        assertEquals(SportSignupCallbackHandler.cancelCallbackData(signupId), cancel.getCallbackData());
    }
}
