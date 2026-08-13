package ru.varino.supportagent.ai.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.varino.supportagent.planner.freetime.FreeTimeService;
import ru.varino.supportagent.planner.freetime.dto.FreeWindowDTO;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
public class FreeTimeTool {
    private final FreeTimeService freeTimeService;
    private final ToolCallLogger toolCallLogger;

    @Tool("""
          Находит свободные окна в расписании студента за указанный период.
          Учитывает учебные пары и спортивные занятия, на которые студент уже записан.
          Рабочий день считается с 08:00 до 22:00.
          """)
    public List<FreeWindowDTO> getFreeWindows(
            @P("Дата начала периода") LocalDate from,
            @P("Дата окончания периода") LocalDate to,
            @P(defaultValue = "30", value = "Минимальная длительность свободного окна в минутах") long minDurationMinutes
    ) throws IOException {
        return toolCallLogger.execute("getFreeWindows", "from=%s, to=%s, minDurationMinutes=%d".formatted(from, to, minDurationMinutes),
                () -> freeTimeService.findFreeWindows(from, to, minDurationMinutes));
    }
}
