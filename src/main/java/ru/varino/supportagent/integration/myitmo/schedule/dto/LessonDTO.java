package ru.varino.supportagent.integration.myitmo.schedule.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;
import java.io.Serializable;

@Data
public class LessonDTO implements Serializable {
    private static final long serialVersionUID = 1L;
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
