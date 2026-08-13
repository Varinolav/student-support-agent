package ru.varino.supportagent.integration.myitmo.schedule;


import api.myitmo.MyItmo;
import api.myitmo.model.DataResponse;
import api.myitmo.model.schedule.Schedule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import ru.varino.supportagent.integration.myitmo.MyItmoUnavailableException;
import ru.varino.supportagent.integration.myitmo.schedule.dto.LessonDTO;
import ru.varino.supportagent.integration.myitmo.schedule.mapper.LessonMapper;

import java.io.IOException;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MyItmoScheduleService {
    private final MyItmo myItmo;
    private final LessonMapper lessonMapper;

    @Cacheable(cacheNames = "myitmo-schedule", key = "#from.toString() + ':' + #to.toString()")
    @Retry(name = "myitmo-read")
    @CircuitBreaker(name = "myitmo-read")
    public List<LessonDTO> getSchedule(LocalDate from, LocalDate to) {
        long startedAt = System.nanoTime();
        log.info("Requesting MyITMO schedule from {} to {}", from, to);
        try {
            DataResponse<List<Schedule>> response = myItmo.getApi().getPersonalSchedule(from, to)
                    .execute().body();

            List<Schedule> scheduleList = response == null || response.getData() == null ? List.of() : response.getData();
            List<LessonDTO> lessons = scheduleList.stream()
                    .flatMap(day -> day.getLessons().stream()
                            .map(lesson -> lessonMapper.toDTO(day.getDate(), lesson)))
                    .toList();
            log.info("Received {} MyITMO schedule lessons in {} ms", lessons.size(), (System.nanoTime() - startedAt) / 1_000_000);
            return lessons;
        } catch (IOException exception) {
            throw new MyItmoUnavailableException("Unable to load MyITMO schedule", exception);
        }
    }
}
