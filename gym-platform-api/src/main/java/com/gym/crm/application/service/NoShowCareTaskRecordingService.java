package com.gym.crm.application.service;

import com.gym.crm.api.NoShowCareTaskRecorder;
import com.gym.crm.api.NoShowCareTaskRequest;
import com.gym.crm.application.port.out.WriteCrmPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
class NoShowCareTaskRecordingService implements NoShowCareTaskRecorder {
    private final WriteCrmPort writePort;

    NoShowCareTaskRecordingService(WriteCrmPort writePort) {
        this.writePort = writePort;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(NoShowCareTaskRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("no-show care task request is required");
        }
        writePort.createNoShowCareTask(new WriteCrmPort.NewNoShowCareTask(
                request.branchId(), request.memberId(), request.bookingId(),
                request.bookingCode(), request.sourceEventId(), request.dueAt()
        ));
    }
}
