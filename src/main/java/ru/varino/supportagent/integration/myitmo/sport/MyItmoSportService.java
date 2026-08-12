package ru.varino.supportagent.integration.myitmo.sport;

import api.myitmo.MyItmo;
import api.myitmo.model.ResultResponse;
import api.myitmo.model.sport.SportSchedule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportLessonDTO;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportSignupResultDTO;
import ru.varino.supportagent.integration.myitmo.sport.mapper.SportLessonMapper;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class MyItmoSportService {
    private final MyItmo myItmo;
    private final SportLessonMapper sportLessonMapper;

    public List<SportLessonDTO> getPersonalCalendar(LocalDate from, LocalDate to) throws IOException {
        ResultResponse<List<SportSchedule>> response = myItmo.getApi()
                .getPersonalSportCalendar(from, to)
                .execute()
                .body();

        return toLessons(response);
    }

    public List<SportLessonDTO> getAvailableLessonsForSignup(
            LocalDate from,
            LocalDate to,
            Long buildingId,
            List<Long> sportTypeIds,
            List<Long> teacherIsu
    ) throws IOException {
        ResultResponse<List<SportSchedule>> response = myItmo.getApi()
                .getSportSchedule(from, to, buildingId, sportTypeIds, teacherIsu)
                .execute()
                .body();

        return toLessons(response);
    }

    public SportSignupResultDTO signInLessons(List<Long> lessonIds) throws IOException {
        if (lessonIds == null || lessonIds.isEmpty()) {
            return new SportSignupResultDTO(false, List.of(), null, "Не указан ни один идентификатор занятия");
        }

        ResultResponse<List<Long>> response = myItmo.getApi()
                .signInLessons(lessonIds)
                .execute()
                .body();

        if (response == null) {
            return new SportSignupResultDTO(false, List.of(), null, "MyITMO не вернул ответ на запись");
        }

        boolean successful = response.getErrorCode() == 0;
        return new SportSignupResultDTO(
                successful,
                response.getResult() == null ? List.of() : response.getResult(),
                successful ? null : response.getErrorCode(),
                successful ? null : response.getErrorMessage()
        );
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
