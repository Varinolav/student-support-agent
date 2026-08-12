package ru.varino.supportagent.task.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.varino.supportagent.task.entity.StudyTask;
import ru.varino.supportagent.task.entity.TaskStatus;

import java.util.UUID;
import java.util.List;
import java.util.Optional;

public interface StudyTaskRepository extends JpaRepository<StudyTask, UUID> {
    List<StudyTask> findByTelegramChatIdAndStatusNot(Long telegramChatId, TaskStatus status);

    Optional<StudyTask> findByIdAndTelegramChatId(UUID id, Long telegramChatId);
}
