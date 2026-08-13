package ru.varino.supportagent.integration.myitmo.schedule;

import api.myitmo.MyItmo;
import api.myitmo.model.DataResponse;
import api.myitmo.model.schedule.Lesson;
import api.myitmo.model.schedule.Schedule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.varino.supportagent.integration.myitmo.MyItmoUnavailableException;
import ru.varino.supportagent.integration.myitmo.schedule.dto.LessonDTO;
import ru.varino.supportagent.integration.myitmo.schedule.mapper.LessonMapper;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MyItmoScheduleServiceTest {
    private static final LocalDate FROM = LocalDate.of(2026, 8, 20);
    private static final LocalDate TO = LocalDate.of(2026, 8, 26);

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private MyItmo myItmo;

    @Mock
    private LessonMapper lessonMapper;

    private MyItmoScheduleService service;

    @BeforeEach
    void setUp() {
        service = new MyItmoScheduleService(myItmo, lessonMapper);
    }

    @Test
    void mapsEveryLessonFromMyItmoResponse() throws Exception {
        DataResponse<List<Schedule>> response = mock(DataResponse.class);
        Schedule firstDay = mock(Schedule.class);
        Schedule secondDay = mock(Schedule.class);
        Lesson firstLesson = mock(Lesson.class);
        Lesson secondLesson = mock(Lesson.class);
        LessonDTO firstDto = new LessonDTO();
        LessonDTO secondDto = new LessonDTO();
        LocalDate firstDate = FROM;
        LocalDate secondDate = FROM.plusDays(1);

        when(myItmo.getApi().getPersonalSchedule(FROM, TO).execute().body()).thenReturn(response);
        when(response.getData()).thenReturn(List.of(firstDay, secondDay));
        when(firstDay.getDate()).thenReturn(firstDate);
        when(secondDay.getDate()).thenReturn(secondDate);
        when(firstDay.getLessons()).thenReturn(List.of(firstLesson));
        when(secondDay.getLessons()).thenReturn(List.of(secondLesson));
        when(lessonMapper.toDTO(firstDate, firstLesson)).thenReturn(firstDto);
        when(lessonMapper.toDTO(secondDate, secondLesson)).thenReturn(secondDto);

        List<LessonDTO> result = service.getSchedule(FROM, TO);

        assertEquals(List.of(firstDto, secondDto), result);
        verify(lessonMapper).toDTO(firstDate, firstLesson);
        verify(lessonMapper).toDTO(secondDate, secondLesson);
    }

    @Test
    void returnsEmptyListWhenMyItmoReturnsNoResponse() throws Exception {
        when(myItmo.getApi().getPersonalSchedule(FROM, TO).execute().body()).thenReturn(null);

        List<LessonDTO> result = service.getSchedule(FROM, TO);

        assertEquals(List.of(), result);
    }

    @Test
    void returnsEmptyListWhenMyItmoResponseHasNoData() throws Exception {
        DataResponse<List<Schedule>> response = mock(DataResponse.class);
        when(myItmo.getApi().getPersonalSchedule(FROM, TO).execute().body()).thenReturn(response);
        when(response.getData()).thenReturn(null);

        List<LessonDTO> result = service.getSchedule(FROM, TO);

        assertEquals(List.of(), result);
    }

    @Test
    void convertsIOExceptionFromMyItmoToUnavailableException() throws Exception {
        IOException exception = new IOException("MyITMO unavailable");
        when(myItmo.getApi().getPersonalSchedule(FROM, TO).execute()).thenThrow(exception);

        MyItmoUnavailableException thrown = assertThrows(
                MyItmoUnavailableException.class,
                () -> service.getSchedule(FROM, TO)
        );

        assertEquals(exception, thrown.getCause());
    }
}
