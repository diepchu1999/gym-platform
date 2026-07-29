package com.gym.checkin.domain;

public enum CheckinDeniedReason {
    QR_EXPIRED,
    QR_ALREADY_USED,
    DUPLICATE_SCAN,
    MEMBER_BLOCKED,
    PACKAGE_EXPIRED,
    TRIAL_DAILY_LIMIT_REACHED,
    KYC_REQUIRED,
    BRANCH_UNAVAILABLE
}
