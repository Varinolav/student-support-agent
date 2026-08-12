package ru.varino.supportagent.planner.freetime;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.varino.supportagent.integration.myitmo.schedule.MyItmoScheduleService;
import ru.varino.supportagent.integration.myitmo.schedule.dto.LessonDTO;
import ru.varino.supportagent.integration.myitmo.sport.MyItmoSportService;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportLessonDTO;
import ru.varino.supportagent.planner.freetime.dto.FreeWindowDTO;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FreeTimeService {
    private static final LocalTime DAY_START = LocalTime.of(8, 0);
    private static final LocalTime DAY_END = LocalTime.of(22, 0);

    private final MyItmoScheduleService scheduleService;
    private final MyItmoSportService sportService;

    public List<FreeWindowDTO> findFreeWindows(LocalDate from, LocalDate to, long minDurationMinutes) throws IOException {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Дата начала периода не может быть позже даты окончания");
        }
        if (minDurationMinutes <= 0) {
            throw new IllegalArgumentException("Минимальная длительность окна должна быть положительной");
        }

        Map<LocalDate, List<BusyInterval>> busyByDate = busyIntervals(from, to).stream()
                .collect(Collectors.groupingBy(BusyInterval::date));

        List<FreeWindowDTO> windows = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            windows.addAll(findWindowsForDay(date, busyByDate.getOrDefault(date, List.of()), minDurationMinutes));
        }
        return windows;
    }

    private List<BusyInterval> busyIntervals(LocalDate from, LocalDate to) throws IOException {
        List<BusyInterval> busy = new ArrayList<>();

        for (LessonDTO lesson : scheduleService.getSchedule(from, to)) {
            if (lesson.getDate() != null && lesson.getStartsAt() != null && lesson.getEndsAt() != null) {
                busy.add(new BusyInterval(lesson.getDate(), lesson.getStartsAt(), lesson.getEndsAt()));
            }
        }

        for (SportLessonDTO lesson : sportService.getPersonalCalendar(from, to)) {
            if (Boolean.TRUE.equals(lesson.getSigned())
                    && lesson.getDate() != null
                    && lesson.getStartsAt() != null
                    && lesson.getEndsAt() != null) {
                busy.add(new BusyInterval(
                        lesson.getDate(),
                        lesson.getStartsAt().toLocalTime(),
                        lesson.getEndsAt().toLocalTime()
                ));
            }
        }

        return busy;
    }

    private List<FreeWindowDTO> findWindowsForDay(
            LocalDate date,
            List<BusyInterval> busyIntervals,
            long minDurationMinutes
    ) {
        List<BusyInterval> sorted = busyIntervals.stream()
                .map(this::limitToDay)
                .filter(interval -> interval.startsAt().isBefore(interval.endsAt()))
                .sorted(Comparator.comparing(BusyInterval::startsAt))
                .toList();

        List<FreeWindowDTO> windows = new ArrayList<>();
        LocalTime cursor = DAY_START;
        for (BusyInterval interval : sorted) {
            addWindowIfLongEnough(windows, date, cursor, interval.startsAt(), minDurationMinutes);
            if (interval.endsAt().isAfter(cursor)) {
                cursor = interval.endsAt();
            }
        }
        addWindowIfLongEnough(windows, date, cursor, DAY_END, minDurationMinutes);
        return windows;
    }

    private BusyInterval limitToDay(BusyInterval interval) {
        LocalTime startsAt = interval.startsAt().isBefore(DAY_START) ? DAY_START : interval.startsAt();
        LocalTime endsAt = interval.endsAt().isAfter(DAY_END) ? DAY_END : interval.endsAt();
        return new BusyInterval(interval.date(), startsAt, endsAt);
    }

    private void addWindowIfLongEnough(
            List<FreeWindowDTO> windows,
            LocalDate date,
            LocalTime startsAt,
            LocalTime endsAt,
            long minDurationMinutes
    ) {
        long durationMinutes = Duration.between(startsAt, endsAt).toMinutes();
        if (durationMinutes >= minDurationMinutes) {
            windows.add(new FreeWindowDTO(date, startsAt, endsAt, durationMinutes));
        }
    }

    private record BusyInterval(LocalDate date, LocalTime startsAt, LocalTime endsAt) {
    }
}
