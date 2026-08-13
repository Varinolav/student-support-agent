package ru.varino.supportagent.integration.myitmo.schedule;

import api.myitmo.MyItmo;
import api.myitmo.model.DataResponse;
import api.myitmo.model.schedule.Lesson;
import api.myitmo.model.schedule.Schedule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.varino.supportagent.cache.AppRedisCacheConfiguration;
import ru.varino.supportagent.integration.myitmo.schedule.dto.LessonDTO;
import ru.varino.supportagent.integration.myitmo.schedule.mapper.LessonMapper;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Testcontainers(disabledWithoutDocker = true)
@SpringJUnitConfig(classes = MyItmoScheduleRedisIntegrationTest.Config.class)
class MyItmoScheduleRedisIntegrationTest {
    private static final LocalDate FROM = LocalDate.of(2026, 8, 20);
    private static final LocalDate TO = LocalDate.of(2026, 8, 26);

    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7.4-alpine")
            .withExposedPorts(6379);

    @Autowired
    private MyItmoScheduleService scheduleService;

    @Autowired
    private MyItmo myItmo;

    @Autowired
    private LessonMapper lessonMapper;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void clearCacheAndMocks() {
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
        clearInvocations(myItmo, lessonMapper);
    }

    @Test
    void loadsScheduleOnceThenReturnsItFromRedis() throws Exception {
        DataResponse<List<Schedule>> response = mock(DataResponse.class);
        Schedule day = mock(Schedule.class);
        Lesson lesson = mock(Lesson.class);
        LessonDTO mappedLesson = new LessonDTO();
        mappedLesson.setDate(FROM);
        mappedLesson.setSubject("Java");

        when(myItmo.getApi().getPersonalSchedule(FROM, TO).execute().body()).thenReturn(response);
        when(response.getData()).thenReturn(List.of(day));
        when(day.getDate()).thenReturn(FROM);
        when(day.getLessons()).thenReturn(List.of(lesson));
        when(lessonMapper.toDTO(FROM, lesson)).thenReturn(mappedLesson);
        clearInvocations(myItmo, lessonMapper);

        List<LessonDTO> firstResult = scheduleService.getSchedule(FROM, TO);
        List<LessonDTO> secondResult = scheduleService.getSchedule(FROM, TO);

        assertEquals(List.of(mappedLesson), firstResult);
        assertEquals(firstResult, secondResult);
        verify(lessonMapper, times(1)).toDTO(FROM, lesson);
    }

    @Configuration
    @EnableCaching
    @Import(AppRedisCacheConfiguration.class)
    static class Config {
        @Bean
        RedisConnectionFactory redisConnectionFactory() {
            RedisStandaloneConfiguration configuration = new RedisStandaloneConfiguration(
                    REDIS.getHost(), REDIS.getMappedPort(6379)
            );
            return new LettuceConnectionFactory(configuration);
        }

        @Bean
        MyItmo myItmo() {
            return mock(MyItmo.class, Answers.RETURNS_DEEP_STUBS);
        }

        @Bean
        LessonMapper lessonMapper() {
            return mock(LessonMapper.class);
        }

        @Bean
        MyItmoScheduleService myItmoScheduleService(MyItmo myItmo, LessonMapper lessonMapper) {
            return new MyItmoScheduleService(myItmo, lessonMapper);
        }
    }
}
