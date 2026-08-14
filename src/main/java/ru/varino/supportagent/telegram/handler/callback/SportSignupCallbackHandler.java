package ru.varino.supportagent.telegram.handler.callback;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import ru.varino.supportagent.integration.myitmo.sport.MyItmoSportService;
import ru.varino.supportagent.integration.myitmo.sport.action.SportSignupAlreadyProcessedException;
import ru.varino.supportagent.integration.myitmo.sport.action.SportSignupEntity;
import ru.varino.supportagent.integration.myitmo.sport.action.SportSignupExpiredException;
import ru.varino.supportagent.integration.myitmo.sport.action.SportSignupService;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportSignupResultDTO;
import ru.varino.supportagent.telegram.handler.TelegramUpdateHandler;
import ru.varino.supportagent.telegram.sender.TelegramSender;

@Component
@Order(20)
@RequiredArgsConstructor
public class SportSignupCallbackHandler implements TelegramUpdateHandler {

    private static final String CALLBACK_PREFIX = "sport-signup:";
    private static final String CONFIRM_PREFIX = CALLBACK_PREFIX + "confirm:";
    private static final String CANCEL_PREFIX = CALLBACK_PREFIX + "cancel:";

    private final SportSignupService sportSignupService;
    private final MyItmoSportService myItmoSportService;
    private final TelegramSender telegramSender;

    public static String confirmCallbackData(UUID signupId) {
        return CONFIRM_PREFIX + signupId;
    }

    public static String cancelCallbackData(UUID signupId) {
        return CANCEL_PREFIX + signupId;
    }

    @Override
    public boolean supports(Update update) {
        return update.hasCallbackQuery()
                && update.getCallbackQuery().getMessage() != null
                && parseCallback(update.getCallbackQuery().getData()).isPresent();
    }

    @Override
    public void handle(Update update) {
        CallbackQuery callback = update.getCallbackQuery();
        ParsedCallback parsedCallback = parseCallback(callback.getData()).orElseThrow();
        long chatId = callback.getMessage().getChatId();
        telegramSender.answerCallback(callback.getId());

        if (parsedCallback.action() == CallbackAction.CANCEL) {
            cancel(parsedCallback.signupId(), chatId);
            return;
        }

        confirm(parsedCallback.signupId(), chatId);
    }

    private void confirm(UUID signupId, long chatId) {
        try {
            SportSignupEntity signup = sportSignupService.claimForConfirmation(signupId, chatId);
            SportSignupResultDTO result;
            try {
                result = myItmoSportService.signInLessons(List.of(signup.getLessonId()));
            } catch (RuntimeException exception) {
                sportSignupService.fail(signupId);
                throw exception;
            }

            if (result.successful()) {
                sportSignupService.complete(signupId);
                telegramSender.sendText(chatId, "Вы записаны на спортивное занятие.");
                return;
            }

            sportSignupService.fail(signupId);
            telegramSender.sendText(chatId, "Не удалось записаться на спортивное занятие. Попробуйте ещё раз.");
        } catch (SportSignupExpiredException exception) {
            telegramSender.sendText(chatId, "Срок подтверждения записи истёк. Создайте новую заявку.");
        } catch (SportSignupAlreadyProcessedException exception) {
            telegramSender.sendText(chatId, "Эта заявка уже обработана.");
        }
    }

    private void cancel(UUID signupId, long chatId) {
        try {
            sportSignupService.cancel(signupId, chatId);
            telegramSender.sendText(chatId, "Запись на спортивное занятие отменена.");
        } catch (SportSignupExpiredException exception) {
            telegramSender.sendText(chatId, "Срок подтверждения записи истёк.");
        } catch (SportSignupAlreadyProcessedException exception) {
            telegramSender.sendText(chatId, "Эта заявка уже обработана.");
        }
    }

    private Optional<ParsedCallback> parseCallback(String callbackData) {
        if (callbackData == null) {
            return Optional.empty();
        }
        if (callbackData.startsWith(CONFIRM_PREFIX)) {
            return parseSignupId(callbackData.substring(CONFIRM_PREFIX.length()))
                    .map(signupId -> new ParsedCallback(CallbackAction.CONFIRM, signupId));
        }
        if (callbackData.startsWith(CANCEL_PREFIX)) {
            return parseSignupId(callbackData.substring(CANCEL_PREFIX.length()))
                    .map(signupId -> new ParsedCallback(CallbackAction.CANCEL, signupId));
        }
        return Optional.empty();
    }

    private Optional<UUID> parseSignupId(String value) {
        try {
            return Optional.of(UUID.fromString(value));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private enum CallbackAction {
        CONFIRM,
        CANCEL
    }

    private record ParsedCallback(CallbackAction action, UUID signupId) {
    }
}
