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

    @Tool("""
          Создаёт учебную задачу пользователя. Используй для каждой отдельной задачи,
          которую пользователь хочет сохранить. Дедлайн можно не передавать, если его не назвали.
          """)
    public StudyTaskDTO createStudyTask(
            @ToolMemoryId Long telegramChatId,
            @P("Краткое название задачи") String title,
            @P("Предмет, к которому относится задача") String subject,
            @P(value = "Необязательный дедлайн задачи", required = false) LocalDate deadline) {
        return studyTaskMapper.toDto(studyTaskService.create(telegramChatId, title, subject, deadline));
    }

    @Tool("Возвращает незавершённые учебные задачи пользователя, отсортированные по дедлайну.")
    public List<StudyTaskDTO> getActiveStudyTasks(@ToolMemoryId Long telegramChatId) {
        return studyTaskService.getActiveTasks(telegramChatId).stream()
                .map(studyTaskMapper::toDto)
                .toList();
    }

    @Tool("Обновляет дедлайн учебной задачи. Используй только для конкретного ID задачи.")
    public StudyTaskDTO updateStudyTaskDeadline(
            @ToolMemoryId Long telegramChatId,
            @P("ID учебной задачи") UUID taskId,
            @P("Новый дедлайн задачи") LocalDate deadline) {
        return studyTaskMapper.toDto(studyTaskService.updateDeadline(telegramChatId, taskId, deadline));
    }

    @Tool("Отмечает учебную задачу выполненной. Используй только по явной просьбе пользователя и для конкретного ID задачи.")
    public StudyTaskDTO markStudyTaskAsDone(
            @ToolMemoryId Long telegramChatId,
            @P("ID выполненной учебной задачи") UUID taskId) {
        return studyTaskMapper.toDto(studyTaskService.markAsDone(telegramChatId, taskId));
    }

    @Tool("Удаляет учебную задачу. Используй только по явной просьбе пользователя и для конкретного ID задачи.")
    public void deleteStudyTask(
            @ToolMemoryId Long telegramChatId,
            @P("ID удаляемой учебной задачи") UUID taskId) {
        studyTaskService.delete(telegramChatId, taskId);
    }
}
