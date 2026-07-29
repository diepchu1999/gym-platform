package com.gym.checkin.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

public record ScanCheckinCommand(
        String nonce,
        String branchCode,
        String deviceId
) {
    private static final int MAX_NONCE_LENGTH = 64;
    private static final int MAX_DEVICE_ID_LENGTH = 60;

    public static ScanCheckinCommand from(String nonce, String branchCode, String deviceId) {
        String normalizedNonce = Validations.requireText(nonce, "nonce");
        if (normalizedNonce.length() > MAX_NONCE_LENGTH) {
            throw DomainException.validation("nonce must be <= " + MAX_NONCE_LENGTH + " characters");
        }

        String normalizedDeviceId = Validations.trimToNull(deviceId);
        if (normalizedDeviceId != null && normalizedDeviceId.length() > MAX_DEVICE_ID_LENGTH) {
            throw DomainException.validation("deviceId must be <= " + MAX_DEVICE_ID_LENGTH + " characters");
        }

        return new ScanCheckinCommand(
                normalizedNonce,
                Validations.requireText(branchCode, "branchCode"),
                normalizedDeviceId
        );
    }
}
