package ru.varino.supportagent.integration.myitmo.sport.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.io.Serializable;

@Data
public class SportLessonDTO implements Serializable {
    private static final long serialVersionUID = 1L;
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
