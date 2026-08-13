package ru.varino.supportagent.integration.myitmo.sport;

import api.myitmo.MyItmo;
import api.myitmo.model.ResultResponse;
import api.myitmo.model.sport.SportLesson;
import api.myitmo.model.sport.SportSchedule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.varino.supportagent.integration.myitmo.MyItmoUnavailableException;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportLessonDTO;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportSignupResultDTO;
import ru.varino.supportagent.integration.myitmo.sport.mapper.SportLessonMapper;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MyItmoSportServiceTest {
    private static final LocalDate FROM = LocalDate.of(2026, 8, 20);
    private static final LocalDate TO = LocalDate.of(2026, 8, 26);

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private MyItmo myItmo;

    @Mock
    private SportLessonMapper sportLessonMapper;

    private MyItmoSportService service;

    @BeforeEach
    void setUp() {
        service = new MyItmoSportService(myItmo, sportLessonMapper);
    }

    @Test
    void mapsLessonsAndSkipsNullDaysAndLessons() throws Exception {
        ResultResponse<List<SportSchedule>> response = mock(ResultResponse.class);
        SportSchedule day = mock(SportSchedule.class);
        SportLesson lesson = mock(SportLesson.class);
        SportLessonDTO dto = new SportLessonDTO();

        when(myItmo.getApi().getPersonalSportCalendar(FROM, TO).execute().body()).thenReturn(response);
        when(response.getResult()).thenReturn(Arrays.asList(null, day));
        when(day.getDate()).thenReturn(FROM);
        when(day.getLessons()).thenReturn(Arrays.asList(null, lesson));
        when(sportLessonMapper.toDto(FROM, lesson)).thenReturn(dto);

        List<SportLessonDTO> result = service.getPersonalCalendar(FROM, TO);

        assertEquals(List.of(dto), result);
        verify(sportLessonMapper).toDto(FROM, lesson);
    }

    @Test
    void returnsEmptyListWhenSportCalendarResponseIsEmpty() throws Exception {
        when(myItmo.getApi().getPersonalSportCalendar(FROM, TO).execute().body()).thenReturn(null);

        assertEquals(List.of(), service.getPersonalCalendar(FROM, TO));
    }

    @Test
    void passesAllFiltersWhenLoadingAvailableLessons() throws Exception {
        ResultResponse<List<SportSchedule>> response = mock(ResultResponse.class);
        List<Long> sportTypeIds = List.of(10L, 20L);
        List<Long> teacherIsu = List.of(30L);

        when(myItmo.getApi().getSportSchedule(FROM, TO, 5L, sportTypeIds, teacherIsu).execute().body()).thenReturn(response);
        when(response.getResult()).thenReturn(List.of());

        assertEquals(List.of(), service.getAvailableLessonsForSignup(FROM, TO, 5L, sportTypeIds, teacherIsu));
    }

    @Test
    void returnsValidationResultWithoutCallingApiWhenLessonIdsAreMissing() throws Exception {
        SportSignupResultDTO result = service.signInLessons(List.of());

        assertEquals(false, result.successful());
        assertEquals(List.of(), result.signedLessonIds());
        assertEquals("Не указан ни один идентификатор занятия", result.errorMessage());
        verifyNoInteractions(myItmo);
    }

    @Test
    void returnsSuccessfulSignupResult() throws Exception {
        ResultResponse<List<Long>> response = mock(ResultResponse.class);
        List<Long> lessonIds = List.of(11L, 12L);
        when(myItmo.getApi().signInLessons(lessonIds).execute().body()).thenReturn(response);
        when(response.getErrorCode()).thenReturn(0);
        when(response.getResult()).thenReturn(lessonIds);

        SportSignupResultDTO result = service.signInLessons(lessonIds);

        assertEquals(true, result.successful());
        assertEquals(lessonIds, result.signedLessonIds());
        assertEquals(null, result.errorCode());
        assertEquals(null, result.errorMessage());
    }

    @Test
    void returnsMyItmoBusinessErrorForUnsuccessfulSignup() throws Exception {
        ResultResponse<List<Long>> response = mock(ResultResponse.class);
        List<Long> lessonIds = List.of(11L);
        when(myItmo.getApi().signInLessons(lessonIds).execute().body()).thenReturn(response);
        when(response.getErrorCode()).thenReturn(403);
        when(response.getErrorMessage()).thenReturn("Нет свободных мест");
        when(response.getResult()).thenReturn(null);

        SportSignupResultDTO result = service.signInLessons(lessonIds);

        assertEquals(false, result.successful());
        assertEquals(List.of(), result.signedLessonIds());
        assertEquals(403, result.errorCode());
        assertEquals("Нет свободных мест", result.errorMessage());
    }

    @Test
    void convertsIOExceptionFromMyItmoToUnavailableException() throws Exception {
        IOException exception = new IOException("MyITMO unavailable");
        when(myItmo.getApi().getPersonalSportCalendar(FROM, TO).execute()).thenThrow(exception);

        MyItmoUnavailableException thrown = assertThrows(
                MyItmoUnavailableException.class,
                () -> service.getPersonalCalendar(FROM, TO)
        );

        assertEquals(exception, thrown.getCause());
    }
}
