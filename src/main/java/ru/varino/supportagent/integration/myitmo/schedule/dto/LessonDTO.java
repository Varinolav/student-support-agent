package ru.varino.supportagent.integration.myitmo.schedule.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class LessonDTO {
    private LocalDate date;
    private long pairId;
    private String subject;
    private LocalTime startsAt;
    private LocalTime endsAt;
    private String room;
    private String building;
    private String format;
    private String onlineUrl;
    private String teacherName;
}
