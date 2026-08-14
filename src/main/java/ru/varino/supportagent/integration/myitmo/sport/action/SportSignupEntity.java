package ru.varino.supportagent.integration.myitmo.sport.action;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sport_signups")
@Data
public class SportSignupEntity {
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;
    @Column(nullable = false)
    private Long telegramChatId;
    @Column(nullable = false)
    private Long lessonId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SportStatus status;
    @Column(nullable = false)
    private Instant expiresAt;
}
