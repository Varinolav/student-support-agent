package ru.varino.supportagent;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.varino.supportagent.ai.ScheduleAssistant;

import java.time.LocalDateTime;
import java.time.ZoneId;

@RestController
@RequestMapping("/api/ai/chat")
@RequiredArgsConstructor
public class Controller {
    private final ScheduleAssistant scheduleAssistant;
    @GetMapping
    public String getSchedule(@RequestParam("value") String message) {
        return scheduleAssistant.chat(LocalDateTime.now(ZoneId.of("Europe/Moscow")), message);
    }
}
