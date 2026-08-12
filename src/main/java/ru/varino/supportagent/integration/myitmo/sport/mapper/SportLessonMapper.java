package ru.varino.supportagent.integration.myitmo.sport.mapper;

import api.myitmo.model.sport.SportLesson;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportLessonDTO;

import java.time.LocalDate;

@Mapper(componentModel = "spring")
public interface SportLessonMapper {
    @Mapping(target = "date", source = "date")
    @Mapping(target = "startsAt", source = "lesson.date")
    @Mapping(target = "endsAt", source = "lesson.dateEnd")
    @Mapping(target = "sectionName", source = "lesson.sectionName")
    @Mapping(target = "roomName", source = "lesson.roomName")
    @Mapping(target = "teacherName", source = "lesson.teacherFio")
    @Mapping(target = "availablePlaces", source = "lesson.available")
    @Mapping(target = "signed", source = "lesson.signed")
    @Mapping(target = "comment", source = "lesson.comment")
    SportLessonDTO toDto(LocalDate date, SportLesson lesson);
}
