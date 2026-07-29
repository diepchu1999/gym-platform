package com.gym.kyc.domain;

import java.time.OffsetDateTime;
import java.util.Objects;

public final class KycRequest {
    private final long id;
    private final String requestCode;
    private final long memberId;
    private final IdentityType identityType;
    private final String identityNumberMasked;
    private final String identityNumberHash;
    private final String frontImageKey;
    private final String backImageKey;
    private final KycRequestStatus status;
    private final OffsetDateTime submittedAt;
    private final Long reviewedBy;
    private final OffsetDateTime reviewedAt;
    private final String rejectionReason;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    private KycRequest(
            long id,
            String requestCode,
            long memberId,
            IdentityType identityType,
            String identityNumberMasked,
            String identityNumberHash,
            String frontImageKey,
            String backImageKey,
            KycRequestStatus status,
            OffsetDateTime submittedAt,
            Long reviewedBy,
            OffsetDateTime reviewedAt,
            String rejectionReason,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        this.id = id;
        this.requestCode = Objects.requireNonNull(requestCode, "requestCode");
        this.memberId = memberId;
        this.identityType = Objects.requireNonNull(identityType, "identityType");
        this.identityNumberMasked = Objects.requireNonNull(identityNumberMasked, "identityNumberMasked");
        this.identityNumberHash = Objects.requireNonNull(identityNumberHash, "identityNumberHash");
        this.frontImageKey = frontImageKey;
        this.backImageKey = backImageKey;
        this.status = Objects.requireNonNull(status, "status");
        this.submittedAt = submittedAt;
        this.reviewedBy = reviewedBy;
        this.reviewedAt = reviewedAt;
        this.rejectionReason = rejectionReason;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static KycRequest of(
            long id,
            String requestCode,
            long memberId,
            IdentityType identityType,
            String identityNumberMasked,
            String identityNumberHash,
            String frontImageKey,
            String backImageKey,
            KycRequestStatus status,
            OffsetDateTime submittedAt,
            Long reviewedBy,
            OffsetDateTime reviewedAt,
            String rejectionReason,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        return new KycRequest(
                id,
                requestCode,
                memberId,
                identityType,
                identityNumberMasked,
                identityNumberHash,
                frontImageKey,
                backImageKey,
                status,
                submittedAt,
                reviewedBy,
                reviewedAt,
                rejectionReason,
                createdAt,
                updatedAt
        );
    }

    public long id() {
        return id;
    }

    public String requestCode() {
        return requestCode;
    }

    public long memberId() {
        return memberId;
    }

    public IdentityType identityType() {
        return identityType;
    }

    public String identityNumberMasked() {
        return identityNumberMasked;
    }

    public String identityNumberHash() {
        return identityNumberHash;
    }

    public String frontImageKey() {
        return frontImageKey;
    }

    public String backImageKey() {
        return backImageKey;
    }

    public KycRequestStatus status() {
        return status;
    }

    public OffsetDateTime submittedAt() {
        return submittedAt;
    }

    public Long reviewedBy() {
        return reviewedBy;
    }

    public OffsetDateTime reviewedAt() {
        return reviewedAt;
    }

    public String rejectionReason() {
        return rejectionReason;
    }

    public OffsetDateTime createdAt() {
        return createdAt;
    }

    public OffsetDateTime updatedAt() {
        return updatedAt;
    }
}
