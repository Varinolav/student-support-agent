package ru.varino.supportagent.integration.myitmo.schedule;


import api.myitmo.MyItmo;
import api.myitmo.model.DataResponse;
import api.myitmo.model.schedule.Schedule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.varino.supportagent.integration.myitmo.schedule.dto.LessonDTO;
import ru.varino.supportagent.integration.myitmo.schedule.mapper.LessonMapper;

import java.io.IOException;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MyItmoScheduleService {
    private final MyItmo myItmo;
    private final LessonMapper lessonMapper;

    public List<LessonDTO> getSchedule(LocalDate from, LocalDate to) throws IOException {
        LocalDate start = LocalDate.of(2026, Month.APRIL, 10);
        DataResponse<List<Schedule>> response = myItmo.getApi().getPersonalSchedule(from, to)
                .execute().body();

        List<Schedule> scheduleList = response == null ? null : response.getData();
        return scheduleList.stream()
                .flatMap(day -> day.getLessons().stream()
                        .map(lesson -> lessonMapper.toDTO(day.getDate(), lesson)))
                .toList();
    }
}
