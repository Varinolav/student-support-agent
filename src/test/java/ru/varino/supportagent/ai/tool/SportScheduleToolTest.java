package ru.varino.supportagent.ai.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.varino.supportagent.cache.SportSignupCandidateCache;
import ru.varino.supportagent.integration.myitmo.sport.MyItmoSportService;
import ru.varino.supportagent.integration.myitmo.sport.action.SportSignupEntity;
import ru.varino.supportagent.integration.myitmo.sport.action.SportSignupService;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportLessonDTO;
import ru.varino.supportagent.telegram.sender.TelegramSender;

@ExtendWith(MockitoExtension.class)
class SportScheduleToolTest {

    private static final long CHAT_ID = 123L;
    private static final long LESSON_ID = 456L;
    private static final LocalDate FROM = LocalDate.of(2026, 8, 20);
    private static final LocalDate TO = LocalDate.of(2026, 8, 26);a


    @Mock
    private MyItmoSportService myItmoSportService;
    @Mock
    private SportSignupCandidateCache sportSignupCandidateCache;
    @Mock
    private SportSignupService sportSignupService;
    @Mock
    private TelegramSender telegramSender;

    private SportScheduleTool sportScheduleTool;

    @BeforeEach
    void setUp() {
        sportScheduleTool = new SportScheduleTool(
                myItmoSportService,
                sportSignupCandidateCache,
                sportSignupService,
                telegramSender,
                new ToolCallLogger()
        );
    }

    @Test
    void storesAvailableLessonsAsCandidatesForCurrentChat() throws Exception {
        SportLessonDTO lesson = lesson();
        List<SportLessonDTO> lessons = List.of(lesson);
        when(myItmoSportService.getAvailableLessonsForSignup(FROM, TO, null, null, null)).thenReturn(lessons);

        List<SportLessonDTO> result = sportScheduleTool.getAvailableSportLessonsForSignup(
                CHAT_ID, FROM, TO, null, null, null
        );

        assertEquals(lessons, result);
        verify(sportSignupCandidateCache).save(CHAT_ID, lessons);
    }

    @Test
    void createsPendingSignupOnlyForLessonFromCandidateCache() {
        SportLessonDTO lesson = lesson();
        UUID signupId = UUID.randomUUID();
        SportSignupEntity signup = new SportSignupEntity();
        signup.setId(signupId);
        when(sportSignupCandidateCache.find(CHAT_ID, LESSON_ID)).thenReturn(Optional.of(lesson));
        when(sportSignupService.createPendingSignup(CHAT_ID, LESSON_ID)).thenReturn(signup);

        String result = sportScheduleTool.prepareSportSignup(CHAT_ID, LESSON_ID);

        assertEquals("Отправил пользователю кнопки для подтверждения записи.", result);
        verify(sportSignupService).createPendingSignup(CHAT_ID, LESSON_ID);
        verify(telegramSender).sendSportSignupConfirmation(CHAT_ID, signupId, """
                Подтвердите запись на спортивное занятие:

                Йога
                Время: 2026-08-20T18:00+03:00 — 2026-08-20T19:00+03:00
                Аудитория: Спортзал
                Преподаватель: Иван Иванов
                Свободных мест: 3
                """);
    }

    private SportLessonDTO lesson() {
        SportLessonDTO lesson = new SportLessonDTO();
        lesson.setId(LESSON_ID);
        lesson.setSectionName("Йога");
        lesson.setStartsAt(OffsetDateTime.parse("2026-08-20T18:00+03:00"));
        lesson.setEndsAt(OffsetDateTime.parse("2026-08-20T19:00+03:00"));
        lesson.setRoomName("Спортзал");
        lesson.setTeacherName("Иван Иванов");
        lesson.setAvailablePlaces(3L);
        return lesson;
    }
}
