package ru.varino.supportagent.integration.myitmo.sport;

import api.myitmo.MyItmo;
import api.myitmo.model.ResultResponse;
import api.myitmo.model.sport.SportSchedule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportLessonDTO;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportSignupResultDTO;
import ru.varino.supportagent.integration.myitmo.sport.mapper.SportLessonMapper;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class MyItmoSportService {
    private final MyItmo myItmo;
    private final SportLessonMapper sportLessonMapper;

    @Cacheable(cacheNames = "myitmo-personal-sport-calendar", key = "#from.toString() + ':' + #to.toString()")
    @Retry(name = "myitmo-read")
    @CircuitBreaker(name = "myitmo-read")
    public List<SportLessonDTO> getPersonalCalendar(LocalDate from, LocalDate to) throws IOException {
        long startedAt = System.nanoTime();
        log.info("Requesting MyITMO personal sport calendar from {} to {}", from, to);
        ResultResponse<List<SportSchedule>> response = myItmo.getApi()
                .getPersonalSportCalendar(from, to)
                .execute()
                .body();

        List<SportLessonDTO> lessons = toLessons(response);
        log.info("Received {} MyITMO personal sport lessons in {} ms", lessons.size(), (System.nanoTime() - startedAt) / 1_000_000);
        return lessons;
    }

    @Cacheable(cacheNames = "myitmo-available-sport-lessons",
            key = "#from.toString() + ':' + #to.toString() + ':' " +
                    "+ #buildingId + ':' " +
                    "+ (#sportTypeIds == null ? '' : #sportTypeIds.toString()) + " +
                    "':' + (#teacherIsu == null ? '' : #teacherIsu.toString())")
    @Retry(name = "myitmo-read")
    @CircuitBreaker(name = "myitmo-read")
    public List<SportLessonDTO> getAvailableLessonsForSignup(
            LocalDate from,
            LocalDate to,
            Long buildingId,
            List<Long> sportTypeIds,
            List<Long> teacherIsu
    ) throws IOException {
        long startedAt = System.nanoTime();
        log.info("Requesting MyITMO available sport lessons from {} to {}, buildingId={}, sportTypes={}, teachers={}",
                from, to, buildingId, count(sportTypeIds), count(teacherIsu));
        ResultResponse<List<SportSchedule>> response = myItmo.getApi()
                .getSportSchedule(from, to, buildingId, sportTypeIds, teacherIsu)
                .execute()
                .body();

        List<SportLessonDTO> lessons = toLessons(response);
        log.info("Received {} MyITMO available sport lessons in {} ms", lessons.size(), (System.nanoTime() - startedAt) / 1_000_000);
        return lessons;
    }

    public SportSignupResultDTO signInLessons(List<Long> lessonIds) throws IOException {
        if (lessonIds == null || lessonIds.isEmpty()) {
            return new SportSignupResultDTO(false, List.of(), null, "Не указан ни один идентификатор занятия");
        }

        long startedAt = System.nanoTime();
        log.info("Requesting MyITMO sport signup for {} lessons", lessonIds.size());
        ResultResponse<List<Long>> response = myItmo.getApi()
                .signInLessons(lessonIds)
                .execute()
                .body();

        if (response == null) {
            return new SportSignupResultDTO(false, List.of(), null, "MyITMO не вернул ответ на запись");
        }

        boolean successful = response.getErrorCode() == 0;
        SportSignupResultDTO result = new SportSignupResultDTO(
                successful,
                response.getResult() == null ? List.of() : response.getResult(),
                successful ? null : response.getErrorCode(),
                successful ? null : response.getErrorMessage()
        );
        log.info("MyITMO sport signup completed: successful={} in {} ms", successful, (System.nanoTime() - startedAt) / 1_000_000);
        return result;
    }

    private int count(List<?> values) {
        return values == null ? 0 : values.size();
    }

    private List<SportLessonDTO> toLessons(ResultResponse<List<SportSchedule>> response) {
        List<SportSchedule> calendar = response == null || response.getResult() == null
                ? List.of()
                : response.getResult();

        return calendar.stream()
                .filter(Objects::nonNull)
                .flatMap(day -> day.getLessons() == null
                        ? java.util.stream.Stream.empty()
                        : day.getLessons().stream()
                                .filter(Objects::nonNull)
                                .map(lesson -> sportLessonMapper.toDto(day.getDate(), lesson)))
                .toList();
    }
}
