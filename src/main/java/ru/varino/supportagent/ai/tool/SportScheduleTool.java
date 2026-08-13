package ru.varino.supportagent.ai.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.varino.supportagent.integration.myitmo.sport.MyItmoSportService;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportLessonDTO;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportSignupResultDTO;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
public class SportScheduleTool {
    private final MyItmoSportService myItmoSportService;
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
    public List<SportLessonDTO> getAvailableSportLessonsForSignup(
            @P("Дата начала периода") LocalDate from,
            @P("Дата окончания периода") LocalDate to,
            @P(value = "Необязательный числовой идентификатор здания ИТМО", required = false) Long buildingId,
            @P(value = "Необязательный список числовых идентификаторов видов спорта", required = false) List<Long> sportTypeIds,
            @P(value = "Необязательный список ISU преподавателей", required = false) List<Long> teacherIsu) throws IOException {
        return toolCallLogger.execute("getAvailableSportLessonsForSignup",
                "from=%s, to=%s, buildingId=%s, sportTypeCount=%d, teacherCount=%d".formatted(
                        from, to, buildingId, sizeOf(sportTypeIds), sizeOf(teacherIsu)),
                () -> myItmoSportService.getAvailableLessonsForSignup(from, to, buildingId, sportTypeIds, teacherIsu));
    }

    @Tool("""
          Записывает студента на занятия ИТМО по их ID. Это действие изменяет запись студента.
          Вызывай только после явного подтверждения пользователя записаться на конкретные ID занятий.
          Если подтверждения ещё нет, не вызывай инструмент: сначала покажи выбранные занятия и попроси подтвердить запись.
          """)
    public SportSignupResultDTO signInSportLessons(
            @P("Список ID занятий, на которые пользователь хочет записаться") List<Long> lessonIds,
            @P("true только если пользователь явно подтвердил запись на эти конкретные занятия") boolean confirmed) throws IOException {
        return toolCallLogger.execute("signInSportLessons", "lessonCount=%d, confirmed=%s".formatted(sizeOf(lessonIds), confirmed), () -> {
            if (!confirmed) {
                return new SportSignupResultDTO(
                        false,
                        List.of(),
                        null,
                        "Для записи нужно явное подтверждение пользователя"
                );
            }
            return myItmoSportService.signInLessons(lessonIds);
        });
    }

    private int sizeOf(List<?> values) {
        return values == null ? 0 : values.size();
    }
}
