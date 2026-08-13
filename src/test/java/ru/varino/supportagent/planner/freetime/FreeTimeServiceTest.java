package ru.varino.supportagent.planner.freetime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.varino.supportagent.integration.myitmo.schedule.MyItmoScheduleService;
import ru.varino.supportagent.integration.myitmo.schedule.dto.LessonDTO;
import ru.varino.supportagent.integration.myitmo.sport.MyItmoSportService;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportLessonDTO;
import ru.varino.supportagent.planner.freetime.dto.FreeWindowDTO;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FreeTimeServiceTest {
    private static final LocalDate DATE = LocalDate.of(2026, 8, 20);

    @Mock
    private MyItmoScheduleService scheduleService;

    @Mock
    private MyItmoSportService sportService;

    private FreeTimeService freeTimeService;

    @BeforeEach
    void setUp() {
        freeTimeService = new FreeTimeService(scheduleService, sportService);
    }

    @Test
    void returnsWholeWorkingDayWhenThereAreNoLessons() throws Exception {
        stubLessons(List.of(), List.of());

        List<FreeWindowDTO> result = freeTimeService.findFreeWindows(DATE, DATE, 30);

        assertEquals(List.of(window(LocalTime.of(8, 0), LocalTime.of(22, 0))), result);
    }

    @Test
    void splitsFreeTimeAroundAcademicAndSignedSportLessons() throws Exception {
        LessonDTO lesson = lesson(LocalTime.of(10, 0), LocalTime.of(11, 30));
        SportLessonDTO signedSport = sportLesson(LocalTime.of(14, 0), LocalTime.of(15, 0), true);
        SportLessonDTO unsignedSport = sportLesson(LocalTime.of(17, 0), LocalTime.of(18, 0), false);
        stubLessons(List.of(lesson), List.of(signedSport, unsignedSport));

        List<FreeWindowDTO> result = freeTimeService.findFreeWindows(DATE, DATE, 30);

        assertEquals(List.of(
                window(LocalTime.of(8, 0), LocalTime.of(10, 0)),
                window(LocalTime.of(11, 30), LocalTime.of(14, 0)),
                window(LocalTime.of(15, 0), LocalTime.of(22, 0))
        ), result);
    }

    @Test
    void limitsLessonsToWorkingDayAndOmitsShortWindows() throws Exception {
        LessonDTO beforeDay = lesson(LocalTime.of(7, 0), LocalTime.of(9, 0));
        LessonDTO afterDay = lesson(LocalTime.of(21, 30), LocalTime.of(23, 0));
        stubLessons(List.of(beforeDay, afterDay), List.of());

        List<FreeWindowDTO> result = freeTimeService.findFreeWindows(DATE, DATE, 60);

        assertEquals(List.of(window(LocalTime.of(9, 0), LocalTime.of(21, 30))), result);
    }

    @Test
    void rejectsInvertedDateRangeBeforeCallingExternalServices() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> freeTimeService.findFreeWindows(DATE.plusDays(1), DATE, 30)
        );

        assertEquals("Дата начала периода не может быть позже даты окончания", exception.getMessage());
    }

    @Test
    void rejectsNonPositiveMinimumWindowDurationBeforeCallingExternalServices() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> freeTimeService.findFreeWindows(DATE, DATE, 0)
        );

        assertEquals("Минимальная длительность окна должна быть положительной", exception.getMessage());
    }

    private void stubLessons(List<LessonDTO> lessons, List<SportLessonDTO> sportLessons) throws Exception {
        when(scheduleService.getSchedule(DATE, DATE)).thenReturn(lessons);
        when(sportService.getPersonalCalendar(DATE, DATE)).thenReturn(sportLessons);
    }

    private LessonDTO lesson(LocalTime startsAt, LocalTime endsAt) {
        LessonDTO lesson = new LessonDTO();
        lesson.setDate(DATE);
        lesson.setStartsAt(startsAt);
        lesson.setEndsAt(endsAt);
        return lesson;
    }

    private SportLessonDTO sportLesson(LocalTime startsAt, LocalTime endsAt, boolean signed) {
        SportLessonDTO lesson = new SportLessonDTO();
        lesson.setDate(DATE);
        lesson.setStartsAt(OffsetDateTime.of(DATE, startsAt, ZoneOffset.UTC));
        lesson.setEndsAt(OffsetDateTime.of(DATE, endsAt, ZoneOffset.UTC));
        lesson.setSigned(signed);
        return lesson;
    }

    private FreeWindowDTO window(LocalTime startsAt, LocalTime endsAt) {
        return new FreeWindowDTO(DATE, startsAt, endsAt, java.time.Duration.between(startsAt, endsAt).toMinutes());
    }
}
