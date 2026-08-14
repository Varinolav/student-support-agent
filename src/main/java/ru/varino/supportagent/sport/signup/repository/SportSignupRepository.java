package ru.varino.supportagent.sport.signup.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import ru.varino.supportagent.sport.signup.entity.SportSignupEntity;

public interface SportSignupRepository extends JpaRepository<SportSignupEntity, UUID> {
    Optional<SportSignupEntity> findByIdAndTelegramChatId(UUID id, Long telegramChatId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select signup from SportSignupEntity signup
            where signup.id = :id and signup.telegramChatId = :telegramChatId
            """)
    Optional<SportSignupEntity> findByIdAndTelegramChatIdForUpdate(
            @Param("id") UUID id,
            @Param("telegramChatId") Long telegramChatId
    );
}
