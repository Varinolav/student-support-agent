package ru.varino.supportagent.task.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.varino.supportagent.task.entity.StudyTask;
import ru.varino.supportagent.task.entity.TaskStatus;
import ru.varino.supportagent.task.exception.TaskNotFoundException;
import ru.varino.supportagent.task.repository.StudyTaskRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StudyTaskService {
    private final StudyTaskRepository studyTaskRepository;

    @Transactional
    public StudyTask create(Long telegramChatId, String title, String subject, LocalDate deadline) {
        StudyTask task = new StudyTask();
        task.setTelegramChatId(telegramChatId);
        task.setTitle(title);
        task.setSubject(subject);
        task.setDeadline(deadline);
        task.setStatus(TaskStatus.TODO);
        task.setCreatedAt(Instant.now());
        return studyTaskRepository.save(task);
    }

    @Transactional(readOnly = true)
    public List<StudyTask> getActiveTasks(Long telegramChatId) {
        return studyTaskRepository.findByTelegramChatIdAndStatusNot(telegramChatId, TaskStatus.DONE).stream()
                .sorted(Comparator.comparing(
                        StudyTask::getDeadline,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .toList();
    }

    @Transactional
    public StudyTask markAsDone(Long telegramChatId, UUID taskId) {
        StudyTask task = findTask(telegramChatId, taskId);
        task.setStatus(TaskStatus.DONE);
        return task;
    }

    @Transactional
    public StudyTask updateDeadline(Long telegramChatId, UUID taskId, LocalDate deadline) {
        StudyTask task = findTask(telegramChatId, taskId);
        task.setDeadline(deadline);
        return task;
    }

    @Transactional
    public void delete(Long telegramChatId, UUID taskId) {
        studyTaskRepository.delete(findTask(telegramChatId, taskId));
    }

    private StudyTask findTask(Long telegramChatId, UUID taskId) {
        return studyTaskRepository.findByIdAndTelegramChatId(taskId, telegramChatId)
                .orElseThrow(TaskNotFoundException::new);
    }
}
