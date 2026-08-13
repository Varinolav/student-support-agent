package ru.varino.supportagent.ai.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.varino.supportagent.task.dto.StudyTaskDTO;
import ru.varino.supportagent.task.mapper.StudyTaskMapper;
import ru.varino.supportagent.task.service.StudyTaskService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StudyTaskTool {
    private final StudyTaskService studyTaskService;
    private final StudyTaskMapper studyTaskMapper;
    private final ToolCallLogger toolCallLogger;

    @Tool("""
          Создаёт учебную задачу пользователя. Используй для каждой отдельной задачи,
          которую пользователь хочет сохранить. Дедлайн можно не передавать, если его не назвали.
          """)
    public StudyTaskDTO createStudyTask(
            @ToolMemoryId Long telegramChatId,
            @P("Краткое название задачи") String title,
            @P("Предмет, к которому относится задача") String subject,
            @P(value = "Необязательный дедлайн задачи", required = false) LocalDate deadline) {
        return toolCallLogger.execute("createStudyTask", "deadline=%s".formatted(deadline),
                () -> studyTaskMapper.toDto(studyTaskService.create(telegramChatId, title, subject, deadline)));
    }

    @Tool("Возвращает незавершённые учебные задачи пользователя, отсортированные по дедлайну.")
    public List<StudyTaskDTO> getActiveStudyTasks(@ToolMemoryId Long telegramChatId) {
        return toolCallLogger.execute("getActiveStudyTasks", "", () -> studyTaskService.getActiveTasks(telegramChatId).stream()
                .map(studyTaskMapper::toDto)
                .toList());
    }

    @Tool("Обновляет дедлайн учебной задачи. Используй только для конкретного ID задачи.")
    public StudyTaskDTO updateStudyTaskDeadline(
            @ToolMemoryId Long telegramChatId,
            @P("ID учебной задачи") UUID taskId,
            @P("Новый дедлайн задачи") LocalDate deadline) {
        return toolCallLogger.execute("updateStudyTaskDeadline", "taskId=%s, deadline=%s".formatted(taskId, deadline),
                () -> studyTaskMapper.toDto(studyTaskService.updateDeadline(telegramChatId, taskId, deadline)));
    }

    @Tool("Отмечает учебную задачу выполненной. Используй только по явной просьбе пользователя и для конкретного ID задачи.")
    public StudyTaskDTO markStudyTaskAsDone(
            @ToolMemoryId Long telegramChatId,
            @P("ID выполненной учебной задачи") UUID taskId) {
        return toolCallLogger.execute("markStudyTaskAsDone", "taskId=%s".formatted(taskId),
                () -> studyTaskMapper.toDto(studyTaskService.markAsDone(telegramChatId, taskId)));
    }

    @Tool("Удаляет учебную задачу. Используй только по явной просьбе пользователя и для конкретного ID задачи.")
    public void deleteStudyTask(
            @ToolMemoryId Long telegramChatId,
            @P("ID удаляемой учебной задачи") UUID taskId) {
        toolCallLogger.execute("deleteStudyTask", "taskId=%s".formatted(taskId), () -> {
            studyTaskService.delete(telegramChatId, taskId);
            return null;
        });
    }
}
