package ru.varino.supportagent.ai.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.varino.supportagent.integration.myitmo.schedule.MyItmoScheduleService;
import ru.varino.supportagent.integration.myitmo.schedule.dto.LessonDTO;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ScheduleTool {
    private final MyItmoScheduleService myItmoScheduleService;
    private final ToolCallLogger toolCallLogger;

    @Tool("""
              Получает расписание ИТМО за указанный период.
              Используй для вопросов о занятиях, преподавателях,
              времени, аудиториях и свободных окнах.
              """)
    public List<LessonDTO> getSchedule(
            @P(value = "Дата, начиная с которой нужно получить ифнормацию о расписании") LocalDate from,
            @P("Дата, заканчивая которой нужно получить ифнормацию о расписании") LocalDate to) throws IOException {
        return toolCallLogger.execute("getSchedule", "from=%s, to=%s".formatted(from, to),
                () -> myItmoScheduleService.getSchedule(from, to));
    }
}
