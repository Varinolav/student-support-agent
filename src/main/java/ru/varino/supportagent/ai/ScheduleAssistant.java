package ru.varino.supportagent.ai;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.spring.AiService;

import java.time.LocalDate;
import java.time.LocalDateTime;

@AiService
public interface ScheduleAssistant {
    @UserMessage("""
              Ты ассистент студента ИТМО.
              Для вопросов о расписании всегда вызывай инструмент getSchedule.
              Для запроса QR-кода, пропуска или кода для турникета всегда вызывай инструмент getQrCode.
              Не придумывай занятия, даты и аудитории.
              Если в вопросе нет периода, уточни его.
              Если не указывается год, используй по умолчанию текущий год.
              Текущий год и время: {{currentTime}}
              {{userMessage}}""")
    String chat(@V("currentTime") LocalDateTime currentTime, @V("userMessage") String userMessage);
}
