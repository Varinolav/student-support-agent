package ru.varino.supportagent.task.dto;

import ru.varino.supportagent.task.entity.TaskStatus;

import java.time.LocalDate;
import java.util.UUID;

public record StudyTaskDTO(
        UUID id,
        String title,
        String subject,
        LocalDate deadline,
        TaskStatus status
) {
}
