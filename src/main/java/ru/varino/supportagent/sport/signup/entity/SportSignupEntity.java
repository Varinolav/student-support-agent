package ru.varino.supportagent.sport.signup.entity;


import jakarta.persistence.*;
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
