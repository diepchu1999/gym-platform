package com.gym.checkin.adapter.out.cache;

import com.gym.checkin.application.port.out.CheckinTokenCachePort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
class RedisCheckinTokenCacheAdapter implements CheckinTokenCachePort {
    private static final String VALUE = "1";
    private static final String NONCE_KEY_PREFIX = "checkin:nonce:";
    private static final String MEMBER_LOCK_KEY_PREFIX = "checkin:lock:member:";

    private final StringRedisTemplate redis;
    private final DefaultRedisScript<Long> consumeNonceScript;

    RedisCheckinTokenCacheAdapter(StringRedisTemplate redis) {
        this.redis = redis;
        this.consumeNonceScript = new DefaultRedisScript<>("""
                if redis.call('GET', KEYS[1]) ~= false then
                    redis.call('DEL', KEYS[1])
                    return 1
                end
                return 0
                """, Long.class);
    }

    @Override
    public void storeActiveNonce(String nonce, Duration ttl) {
        redis.opsForValue().set(nonceKey(nonce), VALUE, ttl);
    }

    @Override
    public boolean consumeNonce(String nonce) {
        Long consumed = redis.execute(consumeNonceScript, List.of(nonceKey(nonce)));
        return Long.valueOf(1L).equals(consumed);
    }

    @Override
    public boolean acquireDuplicateScanLock(long memberId, Duration ttl) {
        Boolean acquired = redis.opsForValue()
                .setIfAbsent(memberLockKey(memberId), VALUE, ttl);
        return Boolean.TRUE.equals(acquired);
    }

    private static String nonceKey(String nonce) {
        return NONCE_KEY_PREFIX + nonce;
    }

    private static String memberLockKey(long memberId) {
        return MEMBER_LOCK_KEY_PREFIX + memberId;
    }
}
