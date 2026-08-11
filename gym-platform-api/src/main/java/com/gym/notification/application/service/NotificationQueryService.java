package com.gym.notification.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.notification.application.port.in.QueryNotificationUseCase;
import com.gym.notification.application.port.out.ReadNotificationPort;
import com.gym.notification.application.query.GetNotificationQuery;
import com.gym.notification.application.query.SearchNotificationsQuery;
import com.gym.notification.application.view.NotificationDetail;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class NotificationQueryService implements QueryNotificationUseCase {
    private final ReadNotificationPort readPort;
    private final BranchDirectory branchDirectory;
    private final MemberDirectory memberDirectory;
    private final BranchAuthorizationService authorizationService;
    private final NotificationViewAssembler assembler;

    NotificationQueryService(
            ReadNotificationPort readPort,
            BranchDirectory branchDirectory,
            MemberDirectory memberDirectory,
            BranchAuthorizationService authorizationService,
            NotificationViewAssembler assembler
    ) {
        this.readPort = readPort;
        this.branchDirectory = branchDirectory;
        this.memberDirectory = memberDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationDetail get(GetNotificationQuery query) {
        ReadNotificationPort.NotificationSource source = requireNotification(
                query.notificationCode()
        );
        BranchRef branch = requireBranchById(source.branchId());
        requireView(query.keycloakUserId(), branch);
        return assembler.assemble(List.of(source)).getFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationDetail> search(SearchNotificationsQuery query) {
        BranchRef branch = branchDirectory.findRefByCode(query.branchCode())
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + query.branchCode()
                ));
        requireView(query.keycloakUserId(), branch);
        MemberRef member = query.memberCode() == null
                ? null
                : memberDirectory.findRefByCode(query.memberCode())
                        .orElseThrow(() -> DomainException.validation(
                                "memberCode not found: " + query.memberCode()
                        ));
        PageResponse<ReadNotificationPort.NotificationSource> source = readPort.search(
                new ReadNotificationPort.SearchCriteria(
                        branch.id(),
                        member == null ? null : member.id(),
                        query.channel(),
                        query.status(),
                        query.scheduledFrom(),
                        query.scheduledTo(),
                        query.pageIndex(),
                        query.size()
                )
        );
        return PageResponse.of(
                assembler.assemble(source.items()),
                source.total(),
                source.page(),
                source.size(),
                source.totalPages(),
                source.hasNext(),
                source.hasPrevious()
        );
    }

    private ReadNotificationPort.NotificationSource requireNotification(String code) {
        return readPort.findByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Notification not found: " + code
                ));
    }

    private BranchRef requireBranchById(long branchId) {
        return branchDirectory.findRefById(branchId)
                .orElseThrow(() -> DomainException.conflict(
                        "Notification branch no longer exists: " + branchId
                ));
    }

    private void requireView(String keycloakUserId, BranchRef branch) {
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.NOTIFICATION_VIEW
        );
    }
}
