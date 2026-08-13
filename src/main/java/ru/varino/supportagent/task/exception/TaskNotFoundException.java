package ru.varino.supportagent.task.exception;

public class TaskNotFoundException extends RuntimeException {
    public TaskNotFoundException() {
        super("Задача не найдена");
    }
}
