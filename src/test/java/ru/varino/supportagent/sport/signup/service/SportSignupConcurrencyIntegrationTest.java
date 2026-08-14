package ru.varino.supportagent.sport.signup.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.varino.supportagent.sport.signup.entity.SportSignupEntity;
import ru.varino.supportagent.sport.signup.entity.SportStatus;
import ru.varino.supportagent.sport.signup.exception.SportSignupAlreadyProcessedException;
import ru.varino.supportagent.sport.signup.repository.SportSignupRepository;

@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.liquibase.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({SportSignupService.class, SportSignupConcurrencyIntegrationTest.CacheConfiguration.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class SportSignupConcurrencyIntegrationTest {

    private static final long CHAT_ID = 123L;
    private static final long LESSON_ID = 456L;

    @Container
    static final GenericContainer<?> POSTGRES = new GenericContainer<>("pgvector/pgvector:pg17")
            .withEnv("POSTGRES_DB", "sport_signup_test")
            .withEnv("POSTGRES_USER", "test")
            .withEnv("POSTGRES_PASSWORD", "test")
            .withExposedPorts(5432);

    @Autowired
    private SportSignupService sportSignupService;

    @Autowired
    private SportSignupRepository sportSignupRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private ExecutorService executor;

    @TestConfiguration(proxyBeanMethods = false)
    static class CacheConfiguration {

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager();
        }
    }

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:postgresql://%s:%d/sport_signup_test".formatted(
                POSTGRES.getHost(), POSTGRES.getMappedPort(5432)));
        registry.add("spring.datasource.username", () -> "test");
        registry.add("spring.datasource.password", () -> "test");
    }

    @BeforeEach
    void setUp() {
        executor = Executors.newFixedThreadPool(2);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    @Test
    void onlyOneConcurrentCallbackCanClaimPendingSignup() throws Exception {
        SportSignupEntity signup = sportSignupService.createPendingSignup(CHAT_ID, LESSON_ID);
        UUID signupId = signup.getId();
        CountDownLatch firstTransactionHasLock = new CountDownLatch(1);
        CountDownLatch allowFirstTransactionToCommit = new CountDownLatch(1);
        CountDownLatch secondTaskStarted = new CountDownLatch(1);

        Future<?> first = executor.submit(() -> lockAndClaimSignup(
                signupId, firstTransactionHasLock, allowFirstTransactionToCommit));
        assertTrue(firstTransactionHasLock.await(5, TimeUnit.SECONDS));

        Future<?> second = executor.submit(() -> {
            secondTaskStarted.countDown();
            return sportSignupService.claimForConfirmation(signupId, CHAT_ID);
        });
        assertTrue(secondTaskStarted.await(5, TimeUnit.SECONDS));
        assertThrows(TimeoutException.class, () -> second.get(200, TimeUnit.MILLISECONDS));

        allowFirstTransactionToCommit.countDown();
        first.get(5, TimeUnit.SECONDS);

        ExecutionException exception = assertThrows(
                ExecutionException.class,
                () -> second.get(5, TimeUnit.SECONDS)
        );
        assertInstanceOf(SportSignupAlreadyProcessedException.class, exception.getCause());
        assertEquals(SportStatus.PROCESSING, sportSignupRepository.findById(signupId).orElseThrow().getStatus());
    }

    private void lockAndClaimSignup(
            UUID signupId,
            CountDownLatch firstTransactionHasLock,
            CountDownLatch allowFirstTransactionToCommit
    ) {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        transaction.executeWithoutResult(ignored -> {
            SportSignupEntity signup = sportSignupRepository.findByIdAndTelegramChatIdForUpdate(signupId, CHAT_ID)
                    .orElseThrow();
            firstTransactionHasLock.countDown();
            await(allowFirstTransactionToCommit);
            signup.setStatus(SportStatus.PROCESSING);
        });
    }

    private void await(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out while waiting for concurrent transaction");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for concurrent transaction", exception);
        }
    }
}
