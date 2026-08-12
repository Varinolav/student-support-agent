package ru.varino.supportagent.planner.freetime.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record FreeWindowDTO(
        LocalDate date,
        LocalTime startsAt,
        LocalTime endsAt,
        long durationMinutes
) {
}
