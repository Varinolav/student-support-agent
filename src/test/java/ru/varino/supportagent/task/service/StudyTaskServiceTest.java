package ru.varino.supportagent.task.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.varino.supportagent.task.entity.StudyTask;
import ru.varino.supportagent.task.entity.TaskStatus;
import ru.varino.supportagent.task.exception.TaskNotFoundException;
import ru.varino.supportagent.task.repository.StudyTaskRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudyTaskServiceTest {
    private static final long CHAT_ID = 123L;

    @Mock
    private StudyTaskRepository studyTaskRepository;

    private StudyTaskService studyTaskService;

    @BeforeEach
    void setUp() {
        studyTaskService = new StudyTaskService(studyTaskRepository);
    }

    @Test
    void createsTodoTaskWithProvidedFields() {
        LocalDate deadline = LocalDate.of(2026, 8, 20);
        when(studyTaskRepository.save(ArgumentMatchers.any(StudyTask.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StudyTask result = studyTaskService.create(CHAT_ID, "Подготовить отчёт", "Java", deadline);

        ArgumentCaptor<StudyTask> taskCaptor = ArgumentCaptor.forClass(StudyTask.class);
        verify(studyTaskRepository).save(taskCaptor.capture());
        StudyTask savedTask = taskCaptor.getValue();
        assertEquals(CHAT_ID, savedTask.getTelegramChatId());
        assertEquals("Подготовить отчёт", savedTask.getTitle());
        assertEquals("Java", savedTask.getSubject());
        assertEquals(deadline, savedTask.getDeadline());
        assertEquals(TaskStatus.TODO, savedTask.getStatus());
        assertNotNull(savedTask.getCreatedAt());
        assertFalse(savedTask.getCreatedAt().isAfter(Instant.now()));
        assertEquals(savedTask, result);
    }

    @Test
    void returnsActiveTasksOrderedByDeadlineWithUndatedTasksLast() {
        StudyTask later = task(LocalDate.of(2026, 8, 22));
        StudyTask noDeadline = task(null);
        StudyTask earlier = task(LocalDate.of(2026, 8, 20));
        when(studyTaskRepository.findByTelegramChatIdAndStatusNot(CHAT_ID, TaskStatus.DONE))
                .thenReturn(List.of(later, noDeadline, earlier));

        List<StudyTask> result = studyTaskService.getActiveTasks(CHAT_ID);

        assertEquals(List.of(earlier, later, noDeadline), result);
        verify(studyTaskRepository).findByTelegramChatIdAndStatusNot(CHAT_ID, TaskStatus.DONE);
    }

    @Test
    void updatesDeadlineForTaskOwnedByChat() {
        UUID taskId = UUID.randomUUID();
        StudyTask task = task(null);
        LocalDate deadline = LocalDate.of(2026, 8, 25);
        when(studyTaskRepository.findByIdAndTelegramChatId(taskId, CHAT_ID)).thenReturn(Optional.of(task));

        StudyTask result = studyTaskService.updateDeadline(CHAT_ID, taskId, deadline);

        assertEquals(deadline, result.getDeadline());
        verify(studyTaskRepository).findByIdAndTelegramChatId(taskId, CHAT_ID);
    }

    @Test
    void marksTaskAsDoneOnlyWhenFoundForChat() {
        UUID taskId = UUID.randomUUID();
        StudyTask task = task(LocalDate.now());
        when(studyTaskRepository.findByIdAndTelegramChatId(taskId, CHAT_ID)).thenReturn(Optional.of(task));

        StudyTask result = studyTaskService.markAsDone(CHAT_ID, taskId);

        assertEquals(TaskStatus.DONE, task.getStatus());
        verify(studyTaskRepository).findByIdAndTelegramChatId(taskId, CHAT_ID);
    }

    @Test
    void deletesTaskFoundForChat() {
        UUID taskId = UUID.randomUUID();
        StudyTask task = task(LocalDate.now());
        when(studyTaskRepository.findByIdAndTelegramChatId(taskId, CHAT_ID)).thenReturn(Optional.of(task));

        studyTaskService.delete(CHAT_ID, taskId);

        verify(studyTaskRepository).delete(task);
    }

    @Test
    void rejectsTaskThatDoesNotBelongToChat() {
        UUID taskId = UUID.randomUUID();
        when(studyTaskRepository.findByIdAndTelegramChatId(taskId, CHAT_ID)).thenReturn(Optional.empty());

        TaskNotFoundException exception = assertThrows(
                TaskNotFoundException.class,
                () -> studyTaskService.markAsDone(CHAT_ID, taskId)
        );

        assertEquals("Задача не найдена", exception.getMessage());
    }

    private StudyTask task(LocalDate deadline) {
        StudyTask task = new StudyTask();
        task.setDeadline(deadline);
        task.setStatus(TaskStatus.TODO);
        return task;
    }
}
