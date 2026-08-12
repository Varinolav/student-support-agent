package ru.varino.supportagent.integration.myitmo.schedule.mapper;

import api.myitmo.model.schedule.Lesson;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.varino.supportagent.integration.myitmo.schedule.dto.LessonDTO;

import java.time.LocalDate;

@Mapper(componentModel = "spring")
public interface LessonMapper {

    @Mapping(target = "date", source = "date")
    @Mapping(target = "startsAt", source = "lesson.timeStart")
    @Mapping(target = "endsAt", source = "lesson.timeEnd")
    @Mapping(target = "subject", source = "lesson.subject")
    @Mapping(target = "teacherName", source = "lesson.teacherName")
    @Mapping(target = "room", source = "lesson.room")
    @Mapping(target = "building", source = "lesson.building")
    @Mapping(target = "format", source = "lesson.format")
    @Mapping(target = "onlineUrl", source = "lesson.zoomUrl")
    LessonDTO toDTO(LocalDate date, Lesson lesson);

}
