package ru.varino.supportagent.sport.signup.cache;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import ru.varino.supportagent.integration.myitmo.sport.dto.SportLessonDTO;

import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class SportSignupCandidateCache {
    private static final String CACHE_NAME = "sport-signup-candidates";
    private final CacheManager cacheManager;

    public void save(Long chatId, List<SportLessonDTO> lessons) {
        Map<Long, SportLessonDTO> lessonsById = lessons.stream()
                .collect(Collectors.toMap(
                        SportLessonDTO::getId,
                        Function.identity()
                ));

        cache().put(chatId, new SportSignupCandidates(lessonsById));
    }

    public Optional<SportLessonDTO> find(Long chatId, Long lessonId) {
        SportSignupCandidates candidates =
                cache().get(chatId, SportSignupCandidates.class);

        if (candidates == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(candidates.lessonsById().get(lessonId));
    }

    private Cache cache() {
        return Objects.requireNonNull(
                cacheManager.getCache(CACHE_NAME),
                "Sport signup candidates cache is not configured"
        );
    }

    public record SportSignupCandidates(Map<Long, SportLessonDTO> lessonsById) implements Serializable {
    }
}
