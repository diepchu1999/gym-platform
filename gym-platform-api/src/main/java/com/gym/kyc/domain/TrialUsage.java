package com.gym.kyc.domain;

import java.time.OffsetDateTime;
import java.util.Objects;

public final class TrialUsage {
    private final long id;
    private final long memberId;
    private final String identityNumberHash;
    private final OffsetDateTime trialStartedAt;
    private final OffsetDateTime trialEndedAt;
    private final TrialUsageStatus status;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    private TrialUsage(
            long id,
            long memberId,
            String identityNumberHash,
            OffsetDateTime trialStartedAt,
            OffsetDateTime trialEndedAt,
            TrialUsageStatus status,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        this.id = id;
        this.memberId = memberId;
        this.identityNumberHash = Objects.requireNonNull(identityNumberHash, "identityNumberHash");
        this.trialStartedAt = Objects.requireNonNull(trialStartedAt, "trialStartedAt");
        this.trialEndedAt = Objects.requireNonNull(trialEndedAt, "trialEndedAt");
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static TrialUsage of(
            long id,
            long memberId,
            String identityNumberHash,
            OffsetDateTime trialStartedAt,
            OffsetDateTime trialEndedAt,
            TrialUsageStatus status,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        return new TrialUsage(
                id,
                memberId,
                identityNumberHash,
                trialStartedAt,
                trialEndedAt,
                status,
                createdAt,
                updatedAt
        );
    }

    public long id() {
        return id;
    }

    public long memberId() {
        return memberId;
    }

    public String identityNumberHash() {
        return identityNumberHash;
    }

    public OffsetDateTime trialStartedAt() {
        return trialStartedAt;
    }

    public OffsetDateTime trialEndedAt() {
        return trialEndedAt;
    }

    public TrialUsageStatus status() {
        return status;
    }

    public OffsetDateTime createdAt() {
        return createdAt;
    }

    public OffsetDateTime updatedAt() {
        return updatedAt;
    }
}
