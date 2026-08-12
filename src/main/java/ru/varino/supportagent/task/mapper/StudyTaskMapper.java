package ru.varino.supportagent.task.mapper;

import org.mapstruct.Mapper;
import ru.varino.supportagent.task.dto.StudyTaskDTO;
import ru.varino.supportagent.task.entity.StudyTask;

@Mapper(componentModel = "spring")
public interface StudyTaskMapper {
    StudyTaskDTO toDto(StudyTask task);
}
