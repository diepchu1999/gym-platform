package com.gym.checkin.domain;

import java.time.OffsetDateTime;
import java.util.Objects;

public final class CheckinToken {
    private final long id;
    private final long memberId;
    private final String nonce;
    private final OffsetDateTime expiresAt;
    private final CheckinTokenStatus status;

    private CheckinToken(
            long id,
            long memberId,
            String nonce,
            OffsetDateTime expiresAt,
            CheckinTokenStatus status
    ) {
        this.id = id;
        this.memberId = memberId;
        this.nonce = Objects.requireNonNull(nonce, "nonce");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        this.status = Objects.requireNonNull(status, "status");
    }

    public static CheckinToken issue(long memberId, String nonce, OffsetDateTime expiresAt) {
        if (memberId <= 0) {
            throw new IllegalArgumentException("memberId must be positive");
        }
        return new CheckinToken(0, memberId, nonce, expiresAt, CheckinTokenStatus.ACTIVE);
    }

    public static CheckinToken rehydrate(
            long id,
            long memberId,
            String nonce,
            OffsetDateTime expiresAt,
            CheckinTokenStatus status
    ) {
        if (id <= 0) {
            throw new IllegalArgumentException("id must be positive");
        }
        if (memberId <= 0) {
            throw new IllegalArgumentException("memberId must be positive");
        }
        return new CheckinToken(id, memberId, nonce, expiresAt, status);
    }

    public long id() {
        return id;
    }

    public long memberId() {
        return memberId;
    }

    public String nonce() {
        return nonce;
    }

    public OffsetDateTime expiresAt() {
        return expiresAt;
    }

    public CheckinTokenStatus status() {
        return status;
    }
}
