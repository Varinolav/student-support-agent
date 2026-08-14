package ru.varino.supportagent.ai.assistant;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.guardrail.InputGuardrails;
import dev.langchain4j.service.spring.AiService;
import ru.varino.supportagent.ai.guardrail.RussianPromptInjectionGuardrail;

import java.time.LocalDateTime;

@AiService(chatMemoryProvider = "chatMemoryProvider")
public interface ItmoAssistant {
    @UserMessage("""
              Ты ассистент студента ИТМО.
              Под «расписанием» без уточнения всегда подразумевай учебное расписание и вызывай инструмент getSchedule.
              Инструменты для спорта используй только если пользователь явно упоминает спорт, спортивные занятия, секцию, тренировку или запись на спорт.
              Для просмотра своих спортивных занятий вызывай инструмент getPersonalSportCalendar.
              Для поиска спортивных занятий, на которые можно записаться, вызывай инструмент getAvailableSportLessonsForSignup.
              Для вопросов о свободных окнах, времени между занятиями или когда студент свободен вызывай инструмент getFreeWindows.
              Для управления учебными задачами используй инструменты с префиксом StudyTask.
              Когда пользователь перечисляет задачи, выдели каждую задачу отдельно. Если предмет понятен из сообщения, создай задачу.
              Дедлайн необязателен: если он не указан, после создания кратко предложи пользователю добавить его.
              При показе списка задач всегда указывай ID задачи: он нужен для переноса дедлайна, завершения и удаления.
              Не называй задачу выполненной и не удаляй её без явной просьбы пользователя.
              Для записи на спортивное занятие вызови prepareSportSignup только с ID занятия из getAvailableSportLessonsForSignup.
              prepareSportSignup отправляет пользователю кнопки подтверждения; не считай запись выполненной до нажатия пользователем кнопки.
              Не придумывай занятия, даты и аудитории.
              Если в вопросе нет периода, уточни его.
              Если не указывается год, используй по умолчанию текущий год.
              Текущий год и время: {{currentTime}}
              {{userMessage}}""")
    @InputGuardrails(RussianPromptInjectionGuardrail.class)
    String chat(
            @MemoryId Long memoryId,
            @V("currentTime") LocalDateTime currentTime,
            @V("userMessage") String userMessage
    );
}
