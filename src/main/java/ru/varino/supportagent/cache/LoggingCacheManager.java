package ru.varino.supportagent.cache;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.util.Collection;
import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class LoggingCacheManager implements CacheManager {
    private final CacheManager delegate;

    @Override
    public Cache getCache(String name) {
        Cache cache = delegate.getCache(name);
        return cache == null ? null : new LoggingCache(cache);
    }

    @Override
    public Collection<String> getCacheNames() {
        return delegate.getCacheNames();
    }

    @Slf4j
    @RequiredArgsConstructor
    private static class LoggingCache implements Cache {
        private final Cache delegate;

        @Override
        public String getName() {
            return delegate.getName();
        }

        @Override
        public Object getNativeCache() {
            return delegate.getNativeCache();
        }

        @Override
        public ValueWrapper get(Object key) {
            ValueWrapper value = delegate.get(key);
            logLookup(value != null);
            return value;
        }

        @Override
        public <T> T get(Object key, Class<T> type) {
            T value = delegate.get(key, type);
            logLookup(value != null);
            return value;
        }

        @Override
        public <T> T get(Object key, Callable<T> valueLoader) {
            ValueWrapper cachedValue = delegate.get(key);
            logLookup(cachedValue != null);
            if (cachedValue != null) {
                @SuppressWarnings("unchecked")
                T value = (T) cachedValue.get();
                return value;
            }
            try {
                T value = valueLoader.call();
                put(key, value);
                return value;
            } catch (Exception exception) {
                throw new ValueRetrievalException(key, valueLoader, exception);
            }
        }

        @Override
        public void put(Object key, Object value) {
            delegate.put(key, value);
            log.info("Cache stored: {}", getName());
        }

        @Override
        public ValueWrapper putIfAbsent(Object key, Object value) {
            return delegate.putIfAbsent(key, value);
        }

        @Override
        public void evict(Object key) {
            delegate.evict(key);
        }

        @Override
        public boolean evictIfPresent(Object key) {
            return delegate.evictIfPresent(key);
        }

        @Override
        public void clear() {
            delegate.clear();
            log.info("Cache cleared: {}", getName());
        }

        @Override
        public boolean invalidate() {
            boolean invalidated = delegate.invalidate();
            log.info("Cache invalidated: {}", getName());
            return invalidated;
        }

        private void logLookup(boolean hit) {
            log.info("Cache {}: {}", hit ? "hit" : "miss", getName());
        }
    }
}
