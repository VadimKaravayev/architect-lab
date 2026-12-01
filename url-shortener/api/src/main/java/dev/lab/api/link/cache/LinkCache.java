package dev.lab.api.link.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

@Slf4j
@Component
public class LinkCache {

    private final static String NOT_FOUND_MARKER = "__nf__";

    private final StringRedisTemplate redis;

    public LinkCache(StringRedisTemplate redis) {
        this.redis = redis;
    }


    public Optional<String> get(String code) {
        try {
            return Optional.ofNullable(code)
                    .map(c -> redis.opsForValue().get("link:" + c));
        } catch (DataAccessException e) {
            log.warn(e.getMessage());
            return Optional.empty();
        }
    }

    public void put(String code, String url, Duration ttl) {
        try {
            redis.opsForValue().set(
                    "link:" + code,
                    url,
                    ttl
            );
        } catch (DataAccessException e) {
            log.warn(e.getMessage());
        }
    }

    public void putNotFound(String code) {
        try {
            redis.opsForValue().set(
                    "link:" + code,
                    NOT_FOUND_MARKER,
                    Duration.ofSeconds(60)
            );
        } catch (DataAccessException e) {
            log.warn("Failed to put nonexisting code: {}", code);
        }
    }

    public void evict(String code) {
        try {
            redis.delete("link:" + code);
            log.info("Code: {} deleted from redis", code);
        } catch (DataAccessException e) {
            log.warn("Failed to evict the cache for code: {}, {}", code, e.getMessage());
        }
    }

    public boolean isMarkedNotFound(String url) {
        return NOT_FOUND_MARKER.equals(url);
    }
}
