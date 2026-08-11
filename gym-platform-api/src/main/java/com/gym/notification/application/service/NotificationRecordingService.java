package com.gym.notification.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.notification.api.NotificationRecorder;
import com.gym.notification.api.NotificationRef;
import com.gym.notification.api.NotificationRequest;
import com.gym.notification.api.NotificationStatus;
import com.gym.notification.application.port.out.WriteNotificationPort;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

@Service
class NotificationRecordingService implements NotificationRecorder {
    private final WriteNotificationPort writePort;
    private final BranchDirectory branchDirectory;
    private final MemberDirectory memberDirectory;
    private final Clock clock;

    NotificationRecordingService(
            WriteNotificationPort writePort,
            BranchDirectory branchDirectory,
            MemberDirectory memberDirectory,
            Clock clock
    ) {
        this.writePort = writePort;
        this.branchDirectory = branchDirectory;
        this.memberDirectory = memberDirectory;
        this.clock = clock;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public NotificationRef enqueue(NotificationRequest request) {
        if (request == null) {
            throw DomainException.validation("notification request is required");
        }
        BranchRef branch = branchDirectory.findRefByCode(request.branchCode())
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + request.branchCode()
                ));
        MemberRef member = request.memberCode() == null
                ? null
                : memberDirectory.findRefByCode(request.memberCode())
                        .orElseThrow(() -> DomainException.validation(
                                "memberCode not found: " + request.memberCode()
                        ));
        OffsetDateTime scheduledAt = request.scheduledAt() == null
                ? OffsetDateTime.now(clock)
                : request.scheduledAt();
        WriteNotificationPort.InsertedNotification inserted = writePort.enqueue(
                new WriteNotificationPort.NewNotification(
                        branch.id(),
                        member == null ? null : member.id(),
                        request.channel(),
                        request.templateCode(),
                        request.payload(),
                        scheduledAt
                )
        );
        return new NotificationRef(
                inserted.code(),
                NotificationStatus.PENDING,
                inserted.scheduledAt()
        );
    }
}
