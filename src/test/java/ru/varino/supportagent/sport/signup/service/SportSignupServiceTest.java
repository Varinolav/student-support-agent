package ru.varino.supportagent.sport.signup.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.varino.supportagent.sport.signup.entity.SportSignupEntity;
import ru.varino.supportagent.sport.signup.entity.SportStatus;
import ru.varino.supportagent.sport.signup.exception.SportSignupExpiredException;
import ru.varino.supportagent.sport.signup.exception.SportSignupNotFoundException;
import ru.varino.supportagent.sport.signup.repository.SportSignupRepository;

@ExtendWith(MockitoExtension.class)
class SportSignupServiceTest {

    private static final long CHAT_ID = 123L;
    private static final long LESSON_ID = 456L;

    @Mock
    private SportSignupRepository sportSignupRepository;

    private SportSignupService sportSignupService;

    @BeforeEach
    void setUp() {
        sportSignupService = new SportSignupService(sportSignupRepository);
    }

    @Test
    void createsPendingSignupForSingleLessonWithTenMinuteTtl() {
        when(sportSignupRepository.save(any(SportSignupEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        Instant beforeCreate = Instant.now();

        SportSignupEntity result = sportSignupService.createPendingSignup(CHAT_ID, LESSON_ID);

        Instant afterCreate = Instant.now();
        ArgumentCaptor<SportSignupEntity> captor = ArgumentCaptor.forClass(SportSignupEntity.class);
        verify(sportSignupRepository).save(captor.capture());
        SportSignupEntity savedSignup = captor.getValue();
        assertEquals(CHAT_ID, savedSignup.getTelegramChatId());
        assertEquals(LESSON_ID, savedSignup.getLessonId());
        assertEquals(SportStatus.PENDING, savedSignup.getStatus());
        assertFalse(savedSignup.getExpiresAt().isBefore(beforeCreate.plus(Duration.ofMinutes(10))));
        assertFalse(savedSignup.getExpiresAt().isAfter(afterCreate.plus(Duration.ofMinutes(10))));
        assertSame(savedSignup, result);
    }

    @Test
    void returnsSignupOnlyForOwningChat() {
        UUID signupId = UUID.randomUUID();
        SportSignupEntity signup = new SportSignupEntity();
        when(sportSignupRepository.findByIdAndTelegramChatId(signupId, CHAT_ID)).thenReturn(Optional.of(signup));

        SportSignupEntity result = sportSignupService.getSignup(signupId, CHAT_ID);

        assertSame(signup, result);
        verify(sportSignupRepository).findByIdAndTelegramChatId(signupId, CHAT_ID);
    }

    @Test
    void rejectsSignupThatDoesNotBelongToChat() {
        UUID signupId = UUID.randomUUID();
        when(sportSignupRepository.findByIdAndTelegramChatId(signupId, CHAT_ID)).thenReturn(Optional.empty());

        SportSignupNotFoundException exception = assertThrows(
                SportSignupNotFoundException.class,
                () -> sportSignupService.getSignup(signupId, CHAT_ID)
        );

        assertEquals("Заявка на запись не найдена", exception.getMessage());
    }

    @Test
    void claimsPendingSignupForConfirmation() {
        UUID signupId = UUID.randomUUID();
        SportSignupEntity signup = new SportSignupEntity();
        signup.setStatus(SportStatus.PENDING);
        signup.setExpiresAt(Instant.now().plus(Duration.ofMinutes(1)));
        when(sportSignupRepository.findByIdAndTelegramChatIdForUpdate(signupId, CHAT_ID))
                .thenReturn(Optional.of(signup));

        SportSignupEntity result = sportSignupService.claimForConfirmation(signupId, CHAT_ID);

        assertSame(signup, result);
        assertEquals(SportStatus.PROCESSING, signup.getStatus());
    }

    @Test
    void expiresPendingSignupBeforeItCanBeConfirmed() {
        UUID signupId = UUID.randomUUID();
        SportSignupEntity signup = new SportSignupEntity();
        signup.setStatus(SportStatus.PENDING);
        signup.setExpiresAt(Instant.now().minusSeconds(1));
        when(sportSignupRepository.findByIdAndTelegramChatIdForUpdate(signupId, CHAT_ID))
                .thenReturn(Optional.of(signup));

        assertThrows(SportSignupExpiredException.class,
                () -> sportSignupService.claimForConfirmation(signupId, CHAT_ID));

        assertEquals(SportStatus.EXPIRED, signup.getStatus());
    }
}
