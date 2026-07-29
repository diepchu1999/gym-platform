package com.gym.security.api;

public enum SecurityPermission {
    MEMBER_CREATE("MEMBER_CREATE"),
    MEMBER_MANAGE("MEMBER_MANAGE"),
    MEMBER_STATUS_MANAGE("MEMBER_STATUS_MANAGE"),
    STAFF_MANAGE("STAFF_MANAGE"),
    RBAC_MANAGE("RBAC_MANAGE"),
    PACKAGE_MANAGE("PACKAGE_MANAGE"),
    PACKAGE_SELL("PACKAGE_SELL"),
    KYC_APPROVE("KYC_APPROVE"),
    CHECKIN_SUPPORT("CHECKIN_SUPPORT");

    private final String code;

    SecurityPermission(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
