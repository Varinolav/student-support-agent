package ru.varino.supportagent.telegram.handler.callback;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import ru.varino.supportagent.integration.myitmo.sport.MyItmoSportService;
import ru.varino.supportagent.integration.myitmo.sport.action.SportSignupEntity;
import ru.varino.supportagent.integration.myitmo.sport.action.SportSignupService;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportSignupResultDTO;
import ru.varino.supportagent.telegram.sender.TelegramSender;

@ExtendWith(MockitoExtension.class)
class SportSignupCallbackHandlerTest {

    private static final long CHAT_ID = 123L;
    private static final long LESSON_ID = 456L;

    @Mock
    private SportSignupService sportSignupService;
    @Mock
    private MyItmoSportService myItmoSportService;
    @Mock
    private TelegramSender telegramSender;
    @Mock
    private Update update;
    @Mock
    private CallbackQuery callback;
    @Mock
    private Message message;

    private SportSignupCallbackHandler handler;

    @BeforeEach
    void setUp() {
        handler = new SportSignupCallbackHandler(sportSignupService, myItmoSportService, telegramSender);
        when(update.hasCallbackQuery()).thenReturn(true);
        when(update.getCallbackQuery()).thenReturn(callback);
        when(callback.getMessage()).thenReturn(message);
        when(message.getChatId()).thenReturn(CHAT_ID);
        when(callback.getId()).thenReturn("callback-id");
    }

    @Test
    void confirmsOnlyLessonStoredInSignup() {
        UUID signupId = UUID.randomUUID();
        SportSignupEntity signup = new SportSignupEntity();
        signup.setLessonId(LESSON_ID);
        signup.setExpiresAt(Instant.now());
        when(callback.getData()).thenReturn(SportSignupCallbackHandler.confirmCallbackData(signupId));
        when(sportSignupService.claimForConfirmation(signupId, CHAT_ID)).thenReturn(signup);
        when(myItmoSportService.signInLessons(List.of(LESSON_ID)))
                .thenReturn(new SportSignupResultDTO(true, List.of(LESSON_ID), null, null));

        assertTrue(handler.supports(update));
        handler.handle(update);

        verify(telegramSender).answerCallback("callback-id");
        verify(myItmoSportService).signInLessons(List.of(LESSON_ID));
        verify(sportSignupService).complete(signupId);
        verify(telegramSender).sendText(CHAT_ID, "Вы записаны на спортивное занятие.");
    }

    @Test
    void cancelsSignupWithoutCallingMyItmo() {
        UUID signupId = UUID.randomUUID();
        when(callback.getData()).thenReturn(SportSignupCallbackHandler.cancelCallbackData(signupId));

        assertTrue(handler.supports(update));
        handler.handle(update);

        verify(sportSignupService).cancel(signupId, CHAT_ID);
        verify(myItmoSportService, never()).signInLessons(List.of(LESSON_ID));
        verify(telegramSender).sendText(CHAT_ID, "Запись на спортивное занятие отменена.");
    }
}
