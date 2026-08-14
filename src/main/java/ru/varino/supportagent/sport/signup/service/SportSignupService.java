package ru.varino.supportagent.sport.signup.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.varino.supportagent.sport.signup.entity.SportSignupEntity;
import ru.varino.supportagent.sport.signup.entity.SportStatus;
import ru.varino.supportagent.sport.signup.exception.SportSignupAlreadyProcessedException;
import ru.varino.supportagent.sport.signup.exception.SportSignupExpiredException;
import ru.varino.supportagent.sport.signup.exception.SportSignupNotFoundException;
import ru.varino.supportagent.sport.signup.repository.SportSignupRepository;

@Service
@RequiredArgsConstructor
public class SportSignupService {

    private static final Duration CONFIRMATION_TTL = Duration.ofMinutes(10);

    private final SportSignupRepository sportSignupRepository;

    @Transactional
    public SportSignupEntity createPendingSignup(Long telegramChatId, Long lessonId) {
        SportSignupEntity signup = new SportSignupEntity();
        signup.setTelegramChatId(Objects.requireNonNull(telegramChatId, "telegramChatId"));
        signup.setLessonId(Objects.requireNonNull(lessonId, "lessonId"));
        signup.setStatus(SportStatus.PENDING);
        signup.setExpiresAt(Instant.now().plus(CONFIRMATION_TTL));
        return sportSignupRepository.save(signup);
    }

    @Transactional(readOnly = true)
    public SportSignupEntity getSignup(UUID signupId, Long telegramChatId) {
        return sportSignupRepository.findByIdAndTelegramChatId(signupId, telegramChatId)
                .orElseThrow(SportSignupNotFoundException::new);
    }

    @Transactional(noRollbackFor = SportSignupExpiredException.class)
    public SportSignupEntity claimForConfirmation(UUID signupId, Long telegramChatId) {
        SportSignupEntity signup = findForUpdate(signupId, telegramChatId);
        ensurePendingAndNotExpired(signup);
        signup.setStatus(SportStatus.PROCESSING);
        return signup;
    }

    @Transactional(noRollbackFor = SportSignupExpiredException.class)
    public SportSignupEntity cancel(UUID signupId, Long telegramChatId) {
        SportSignupEntity signup = findForUpdate(signupId, telegramChatId);
        ensurePendingAndNotExpired(signup);
        signup.setStatus(SportStatus.CANCELLED);
        return signup;
    }

    @Transactional
    public void complete(UUID signupId) {
        updateProcessingStatus(signupId, SportStatus.COMPLETED);
    }

    @Transactional
    public void fail(UUID signupId) {
        updateProcessingStatus(signupId, SportStatus.FAILED);
    }

    private SportSignupEntity findForUpdate(UUID signupId, Long telegramChatId) {
        return sportSignupRepository.findByIdAndTelegramChatIdForUpdate(signupId, telegramChatId)
                .orElseThrow(SportSignupNotFoundException::new);
    }

    private void ensurePendingAndNotExpired(SportSignupEntity signup) {
        if (signup.getStatus() != SportStatus.PENDING) {
            throw new SportSignupAlreadyProcessedException();
        }
        if (!signup.getExpiresAt().isAfter(Instant.now())) {
            signup.setStatus(SportStatus.EXPIRED);
            throw new SportSignupExpiredException();
        }
    }

    private void updateProcessingStatus(UUID signupId, SportStatus status) {
        SportSignupEntity signup = sportSignupRepository.findById(signupId)
                .orElseThrow(SportSignupNotFoundException::new);
        if (signup.getStatus() == SportStatus.PROCESSING) {
            signup.setStatus(status);
        }
    }
}
