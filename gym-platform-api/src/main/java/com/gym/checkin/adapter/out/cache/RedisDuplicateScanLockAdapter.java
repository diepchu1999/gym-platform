package com.gym.checkin.adapter.out.cache;

import com.gym.checkin.application.port.out.DuplicateScanLockPort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
class RedisDuplicateScanLockAdapter implements DuplicateScanLockPort {
    private static final String MEMBER_LOCK_KEY_PREFIX = "checkin:lock:member:";

    private final StringRedisTemplate redis;
    private final DefaultRedisScript<Long> releaseLockScript;

    RedisDuplicateScanLockAdapter(StringRedisTemplate redis) {
        this.redis = redis;
        this.releaseLockScript = new DefaultRedisScript<>("""
                if redis.call('GET', KEYS[1]) == ARGV[1] then
                    return redis.call('DEL', KEYS[1])
                end
                return 0
                """, Long.class);
    }

    @Override
    public boolean acquireDuplicateScanLock(long memberId, String ownerToken, Duration ttl) {
        Boolean acquired = redis.opsForValue()
                .setIfAbsent(memberLockKey(memberId), ownerToken, ttl);
        return Boolean.TRUE.equals(acquired);
    }

    @Override
    public void releaseDuplicateScanLock(long memberId, String ownerToken) {
        redis.execute(
                releaseLockScript,
                List.of(memberLockKey(memberId)),
                ownerToken
        );
    }

    private static String memberLockKey(long memberId) {
        return MEMBER_LOCK_KEY_PREFIX + memberId;
    }
}
