package com.gym.checkin.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.checkin.application.command.ScanCheckinCommand;
import com.gym.checkin.application.port.in.ScanCheckinUseCase;
import com.gym.checkin.application.port.out.DuplicateScanLockPort;
import com.gym.checkin.application.port.out.ReadCheckinTokenPort;
import com.gym.checkin.application.port.out.WriteCheckinLogPort;
import com.gym.checkin.application.port.out.WriteCheckinTokenPort;
import com.gym.checkin.application.view.CheckinScanView;
import com.gym.checkin.application.view.CheckinMemberView;
import com.gym.checkin.domain.CheckinAccessPolicy;
import com.gym.checkin.domain.CheckinDecision;
import com.gym.checkin.domain.CheckinDeniedReason;
import com.gym.checkin.domain.CheckinMembershipAccess;
import com.gym.checkin.domain.CheckinResult;
import com.gym.checkin.domain.CheckinToken;
import com.gym.checkin.domain.CheckinTokenStatus;
import com.gym.checkin.domain.CheckinType;
import com.gym.kyc.api.KycDirectory;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.membership.api.MembershipDirectory;
import com.gym.membership.api.MembershipRef;
import com.gym.shared.error.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

@Service
class ScanCheckinService implements ScanCheckinUseCase {
    private static final Logger LOGGER = LoggerFactory.getLogger(ScanCheckinService.class);
    private static final Duration DUPLICATE_SCAN_LOCK_TTL = Duration.ofMinutes(3);
    private static final ZoneId CHECKIN_DATE_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final CheckinAccessPolicy ACCESS_POLICY = new CheckinAccessPolicy();

    private final ReadCheckinTokenPort readCheckinTokenPort;
    private final WriteCheckinTokenPort writeCheckinTokenPort;
    private final WriteCheckinLogPort writeCheckinLogPort;
    private final DuplicateScanLockPort duplicateScanLockPort;
    private final BranchDirectory branchDirectory;
    private final MemberDirectory memberDirectory;
    private final MembershipDirectory membershipDirectory;
    private final KycDirectory kycDirectory;
    private final Clock clock;

    ScanCheckinService(
            ReadCheckinTokenPort readCheckinTokenPort,
            WriteCheckinTokenPort writeCheckinTokenPort,
            WriteCheckinLogPort writeCheckinLogPort,
            DuplicateScanLockPort duplicateScanLockPort,
            BranchDirectory branchDirectory,
            MemberDirectory memberDirectory,
            MembershipDirectory membershipDirectory,
            KycDirectory kycDirectory,
            Clock clock
    ) {
        this.readCheckinTokenPort = readCheckinTokenPort;
        this.writeCheckinTokenPort = writeCheckinTokenPort;
        this.writeCheckinLogPort = writeCheckinLogPort;
        this.duplicateScanLockPort = duplicateScanLockPort;
        this.branchDirectory = branchDirectory;
        this.memberDirectory = memberDirectory;
        this.membershipDirectory = membershipDirectory;
        this.kycDirectory = kycDirectory;
        this.clock = clock;
    }

    @Override
    @Transactional
    public CheckinScanView handle(ScanCheckinCommand command) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        LocalDate checkinDate = LocalDate.now(clock.withZone(CHECKIN_DATE_ZONE));
        BranchRef branch = branchDirectory.findRefByCode(command.branchCode())
                .orElseThrow(() -> DomainException.validation("branchCode not found: " + command.branchCode()));

        Optional<CheckinToken> maybeToken = readCheckinTokenPort.findByNonce(command.nonce());
        if (maybeToken.isEmpty()) {
            LOGGER.warn(
                    "Rejected unknown check-in nonce at branchCode={} deviceId={}",
                    command.branchCode(),
                    command.deviceId()
            );
            return denied(CheckinDeniedReason.QR_EXPIRED, null, null);
        }

        CheckinToken token = maybeToken.get();
        MemberRef member = memberDirectory.findRefById(token.memberId()).orElse(null);
        CheckinMemberView memberView = toMemberView(member);
        Optional<MembershipRef> maybeMembership = membershipDirectory.findActiveByMember(token.memberId());
        CheckinMembershipAccess membershipAccess = maybeMembership.map(ScanCheckinService::toAccess).orElse(null);
        CheckinType logType = defaultType(membershipAccess);
        Long membershipId = membershipAccess == null ? null : membershipAccess.id();

        CheckinDeniedReason invalidTokenReason = invalidTokenReason(token, now);
        if (invalidTokenReason != null) {
            insertDeniedLog(
                    token,
                    branch,
                    membershipId,
                    logType,
                    now,
                    checkinDate,
                    invalidTokenReason,
                    command.deviceId()
            );
            return denied(invalidTokenReason, logType, memberView);
        }

        boolean kycApproved = membershipAccess == null
                || !membershipAccess.isTrial()
                || kycDirectory.isKycApproved(token.memberId());
        CheckinDecision decision = ACCESS_POLICY.evaluate(
                branch.active(),
                member == null ? null : member.status().name(),
                membershipAccess,
                kycApproved
        );

        if (!decision.allowed()) {
            insertDeniedLog(
                    token,
                    branch,
                    decision.membershipId(),
                    decision.type(),
                    now,
                    checkinDate,
                    decision.deniedReason(),
                    command.deviceId()
            );
            return denied(decision.deniedReason(), decision.type(), memberView);
        }

        String lockOwner = UUID.randomUUID().toString();
        if (!duplicateScanLockPort.acquireDuplicateScanLock(
                token.memberId(),
                lockOwner,
                DUPLICATE_SCAN_LOCK_TTL
        )) {
            insertDeniedLog(
                    token,
                    branch,
                    decision.membershipId(),
                    decision.type(),
                    now,
                    checkinDate,
                    CheckinDeniedReason.DUPLICATE_SCAN,
                    command.deviceId()
            );
            return denied(CheckinDeniedReason.DUPLICATE_SCAN, decision.type(), memberView);
        }

        boolean retainLock = false;
        try {
            int consumed = writeCheckinTokenPort.consumeActiveNonce(command.nonce(), now);
            if (consumed == 0) {
                CheckinDeniedReason reason = tokenRejectedReason(token, now);
                insertDeniedLog(
                        token,
                        branch,
                        decision.membershipId(),
                        decision.type(),
                        now,
                        checkinDate,
                        reason,
                        command.deviceId()
                );
                return denied(reason, decision.type(), memberView);
            }

            Optional<Long> logId = writeCheckinLogPort.insertAllowed(newLog(
                    token,
                    branch,
                    decision.membershipId(),
                    decision.type(),
                    now,
                    checkinDate,
                    CheckinResult.ALLOWED,
                    null,
                    command.deviceId()
            ));
            if (logId.isEmpty()) {
                insertDeniedLog(
                        token,
                        branch,
                        decision.membershipId(),
                        decision.type(),
                        now,
                        checkinDate,
                        CheckinDeniedReason.TRIAL_DAILY_LIMIT_REACHED,
                        command.deviceId()
                );
                return denied(
                        CheckinDeniedReason.TRIAL_DAILY_LIMIT_REACHED,
                        decision.type(),
                        memberView
                );
            }

            releaseLockOnTransactionRollback(token.memberId(), lockOwner);
            retainLock = true;
            return new CheckinScanView(
                    CheckinResult.ALLOWED,
                    null,
                    decision.type(),
                    memberView
            );
        } finally {
            if (!retainLock) {
                duplicateScanLockPort.releaseDuplicateScanLock(token.memberId(), lockOwner);
            }
        }
    }

    private void insertDeniedLog(
            CheckinToken token,
            BranchRef branch,
            Long membershipId,
            CheckinType type,
            OffsetDateTime checkinTime,
            LocalDate checkinDate,
            CheckinDeniedReason reason,
            String deviceId
    ) {
        writeCheckinLogPort.insertDenied(newLog(
                token,
                branch,
                membershipId,
                type,
                checkinTime,
                checkinDate,
                CheckinResult.DENIED,
                reason,
                deviceId
        ));
    }

    private static WriteCheckinLogPort.NewCheckinLog newLog(
            CheckinToken token,
            BranchRef branch,
            Long membershipId,
            CheckinType type,
            OffsetDateTime checkinTime,
            LocalDate checkinDate,
            CheckinResult result,
            CheckinDeniedReason reason,
            String deviceId
    ) {
        return new WriteCheckinLogPort.NewCheckinLog(
                token.memberId(),
                branch.id(),
                membershipId,
                type,
                checkinTime,
                checkinDate,
                result,
                reason,
                deviceId
        );
    }

    private static CheckinScanView denied(
            CheckinDeniedReason reason,
            CheckinType type,
            CheckinMemberView member
    ) {
        return new CheckinScanView(CheckinResult.DENIED, reason, type, member);
    }

    private static CheckinMemberView toMemberView(MemberRef member) {
        return member == null ? null : new CheckinMemberView(member.code(), member.fullName());
    }

    private static CheckinDeniedReason tokenRejectedReason(CheckinToken token, OffsetDateTime now) {
        if (token.status() != CheckinTokenStatus.ACTIVE) {
            return CheckinDeniedReason.QR_ALREADY_USED;
        }
        if (!token.expiresAt().isAfter(now)) {
            return CheckinDeniedReason.QR_EXPIRED;
        }
        return CheckinDeniedReason.QR_ALREADY_USED;
    }

    private static CheckinDeniedReason invalidTokenReason(CheckinToken token, OffsetDateTime now) {
        if (token.status() != CheckinTokenStatus.ACTIVE) {
            return CheckinDeniedReason.QR_ALREADY_USED;
        }
        if (!token.expiresAt().isAfter(now)) {
            return CheckinDeniedReason.QR_EXPIRED;
        }
        return null;
    }

    private void releaseLockOnTransactionRollback(long memberId, String lockOwner) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) {
                    duplicateScanLockPort.releaseDuplicateScanLock(memberId, lockOwner);
                }
            }
        });
    }

    private static CheckinMembershipAccess toAccess(MembershipRef membership) {
        return new CheckinMembershipAccess(
                membership.id(),
                membership.packageType().name(),
                membership.dailyCheckinLimit()
        );
    }

    private static CheckinType defaultType(CheckinMembershipAccess membership) {
        if (membership == null) {
            return CheckinType.PAID;
        }
        return membership.isTrial() ? CheckinType.TRIAL : CheckinType.PAID;
    }
}
