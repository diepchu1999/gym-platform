package com.gym.kyc.domain;

import java.time.OffsetDateTime;
import java.util.Objects;

public final class StudentVerification {
    private final long id;
    private final String verificationCode;
    private final long memberId;
    private final String schoolName;
    private final String studentCardImageKey;
    private final StudentVerificationStatus status;
    private final OffsetDateTime expiredAt;
    private final Long reviewedBy;
    private final OffsetDateTime reviewedAt;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    private StudentVerification(
            long id,
            String verificationCode,
            long memberId,
            String schoolName,
            String studentCardImageKey,
            StudentVerificationStatus status,
            OffsetDateTime expiredAt,
            Long reviewedBy,
            OffsetDateTime reviewedAt,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        this.id = id;
        this.verificationCode = Objects.requireNonNull(verificationCode, "verificationCode");
        this.memberId = memberId;
        this.schoolName = Objects.requireNonNull(schoolName, "schoolName");
        this.studentCardImageKey = studentCardImageKey;
        this.status = Objects.requireNonNull(status, "status");
        this.expiredAt = expiredAt;
        this.reviewedBy = reviewedBy;
        this.reviewedAt = reviewedAt;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static StudentVerification of(
            long id,
            String verificationCode,
            long memberId,
            String schoolName,
            String studentCardImageKey,
            StudentVerificationStatus status,
            OffsetDateTime expiredAt,
            Long reviewedBy,
            OffsetDateTime reviewedAt,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        return new StudentVerification(
                id,
                verificationCode,
                memberId,
                schoolName,
                studentCardImageKey,
                status,
                expiredAt,
                reviewedBy,
                reviewedAt,
                createdAt,
                updatedAt
        );
    }

    public long id() {
        return id;
    }

    public String verificationCode() {
        return verificationCode;
    }

    public long memberId() {
        return memberId;
    }

    public String schoolName() {
        return schoolName;
    }

    public String studentCardImageKey() {
        return studentCardImageKey;
    }

    public StudentVerificationStatus status() {
        return status;
    }

    public OffsetDateTime expiredAt() {
        return expiredAt;
    }

    public Long reviewedBy() {
        return reviewedBy;
    }

    public OffsetDateTime reviewedAt() {
        return reviewedAt;
    }

    public OffsetDateTime createdAt() {
        return createdAt;
    }

    public OffsetDateTime updatedAt() {
        return updatedAt;
    }
}
