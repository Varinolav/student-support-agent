package ru.varino.supportagent.integration.myitmo.sport.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
public class SportLessonDTO {
    private LocalDate date;
    private long id;
    private String sectionName;
    private OffsetDateTime startsAt;
    private OffsetDateTime endsAt;
    private String roomName;
    private String teacherName;
    private Long availablePlaces;
    private Boolean signed;
    private String comment;
}
