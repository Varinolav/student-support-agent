package ru.varino.supportagent.integration.myitmo.sport.dto;

import java.util.List;

public record SportSignupResultDTO(
        boolean successful,
        List<Long> signedLessonIds,
        Integer errorCode,
        String errorMessage
) {
}
