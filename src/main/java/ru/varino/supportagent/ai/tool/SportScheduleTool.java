package ru.varino.supportagent.ai.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.varino.supportagent.cache.SportSignupCandidateCache;
import ru.varino.supportagent.integration.myitmo.sport.MyItmoSportService;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportLessonDTO;
import ru.varino.supportagent.integration.myitmo.sport.action.SportSignupEntity;
import ru.varino.supportagent.integration.myitmo.sport.action.SportSignupService;
import ru.varino.supportagent.telegram.sender.TelegramSender;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
public class SportScheduleTool {
    private final MyItmoSportService myItmoSportService;
    private final SportSignupCandidateCache sportSignupCandidateCache;
    private final SportSignupService sportSignupService;
    private final TelegramSender telegramSender;
    private final ToolCallLogger toolCallLogger;

    @Tool("""
          Получает персональный календарь спортивных занятий ИТМО, включая уже прошедшие.
          Используй для вопросов о спортивных занятиях, секциях, записи, свободных местах,
          времени, аудитории и тренере за указанный период.
          """)
    public List<SportLessonDTO> getPersonalSportCalendar(
            @P("Дата начала периода") LocalDate from,
            @P("Дата окончания периода") LocalDate to) throws IOException {
        return toolCallLogger.execute("getPersonalSportCalendar", "from=%s, to=%s".formatted(from, to),
                () -> myItmoSportService.getPersonalCalendar(from, to));
    }

    @Tool("""
          Возвращает спортивные занятия ИТМО, доступные для записи, за указанный период.
          Используй, когда студент хочет найти занятие или секцию, на которые можно записаться.
          Фильтры по зданию, виду спорта и преподавателю указывай только если пользователь их назвал.
          """)
    public List<SportLessonDTO> getAvailableSportLessonsForSignup(@ToolMemoryId Long telegramChatId,
            @P("Дата начала периода") LocalDate from,
            @P("Дата окончания периода") LocalDate to,
            @P(value = "Необязательный числовой идентификатор здания ИТМО", required = false) Long buildingId,
            @P(value = "Необязательный список числовых идентификаторов видов спорта", required = false) List<Long> sportTypeIds,
            @P(value = "Необязательный список ISU преподавателей", required = false) List<Long> teacherIsu) throws IOException {
        return toolCallLogger.execute("getAvailableSportLessonsForSignup",
                "from=%s, to=%s, buildingId=%s, sportTypeCount=%d, teacherCount=%d".formatted(
                        from, to, buildingId, sizeOf(sportTypeIds), sizeOf(teacherIsu)),
                () -> {
                    List<SportLessonDTO> lessons = myItmoSportService
                            .getAvailableLessonsForSignup(from, to, buildingId, sportTypeIds, teacherIsu);
                    sportSignupCandidateCache.save(telegramChatId, lessons);
                    return lessons;
                });
    }

    @Tool("""
          Создаёт заявку на запись на выбранное спортивное занятие и отправляет пользователю кнопки подтверждения.
          Вызывай только для ID занятия, полученного через getAvailableSportLessonsForSignup в текущем чате.
          Этот инструмент не записывает пользователя в ИТМО сам.
          """)
    public String prepareSportSignup(
            @ToolMemoryId Long telegramChatId,
            @P("ID выбранного спортивного занятия") Long lessonId) {
        return toolCallLogger.execute("prepareSportSignup", "lessonId=%s".formatted(lessonId), () -> {
            SportLessonDTO lesson = sportSignupCandidateCache.find(telegramChatId, lessonId).orElse(null);
            if (lesson == null) {
                return "Не удалось найти выбранное занятие. Покажи пользователю актуальный список занятий и попроси выбрать ID снова.";
            }

            SportSignupEntity signup = sportSignupService.createPendingSignup(telegramChatId, lessonId);
            telegramSender.sendSportSignupConfirmation(telegramChatId, signup.getId(), confirmationText(lesson));
            return "Отправил пользователю кнопки для подтверждения записи.";
        });
    }

    private String confirmationText(SportLessonDTO lesson) {
        return """
                Подтвердите запись на спортивное занятие:

                %s
                Время: %s — %s
                Аудитория: %s
                Преподаватель: %s
                Свободных мест: %s
                """.formatted(
                valueOrDash(lesson.getSectionName()),
                valueOrDash(lesson.getStartsAt()),
                valueOrDash(lesson.getEndsAt()),
                valueOrDash(lesson.getRoomName()),
                valueOrDash(lesson.getTeacherName()),
                valueOrDash(lesson.getAvailablePlaces())
        );
    }

    private String valueOrDash(Object value) {
        return value == null ? "—" : value.toString();
    }

    private int sizeOf(List<?> values) {
        return values == null ? 0 : values.size();
    }
}
