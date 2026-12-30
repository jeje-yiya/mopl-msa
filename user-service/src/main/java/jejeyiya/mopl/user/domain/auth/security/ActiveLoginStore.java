package jejeyiya.mopl.user.domain.auth.security;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ActiveLoginStore {

    private static final String KEY_PREFIX = "mopl:auth:active-login:";

    private final StringRedisTemplate redis;

    public void activate(UUID userId, UUID loginId, Duration ttl) {
        redis.opsForValue().set(
                KEY_PREFIX + userId,
                loginId.toString(),
                Expiration.from(ttl)
        );
    }

    public boolean isActive(String userId, String sid) {
        if (userId == null || sid == null) {
            return false;
        }

        return sid.equals(redis.opsForValue().get(KEY_PREFIX + userId));
    }
}