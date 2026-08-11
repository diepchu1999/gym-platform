package com.gym.audit.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.audit.application.port.out.WriteAuditLogPort;
import com.gym.security.api.RequestContextProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
class AuditRecordingService implements AuditRecorder {
    private final WriteAuditLogPort writeAuditLogPort;
    private final RequestContextProvider requestContextProvider;
    private final AuditSnapshotPolicy snapshotPolicy;

    AuditRecordingService(
            WriteAuditLogPort writeAuditLogPort,
            RequestContextProvider requestContextProvider,
            AuditSnapshotPolicy snapshotPolicy
    ) {
        this.writeAuditLogPort = writeAuditLogPort;
        this.requestContextProvider = requestContextProvider;
        this.snapshotPolicy = snapshotPolicy;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuditRecord record) {
        snapshotPolicy.requireSafe(record.beforeSnapshot());
        snapshotPolicy.requireSafe(record.afterSnapshot());
        writeAuditLogPort.insert(
                record,
                requestContextProvider.currentIpAddress().orElse(null)
        );
    }
}
