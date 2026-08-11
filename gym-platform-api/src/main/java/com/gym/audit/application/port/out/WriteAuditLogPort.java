package com.gym.audit.application.port.out;

import com.gym.audit.api.AuditRecord;

public interface WriteAuditLogPort {
    void insert(AuditRecord record, String ipAddress);
}
