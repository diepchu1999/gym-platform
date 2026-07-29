package com.gym.checkin.application.service;

import com.gym.checkin.application.command.IssueCheckinQrTokenCommand;
import com.gym.checkin.application.port.in.IssueCheckinQrTokenUseCase;
import com.gym.checkin.application.port.out.CheckinTokenCachePort;
import com.gym.checkin.application.port.out.WriteCheckinTokenPort;
import com.gym.checkin.application.view.CheckinQrTokenView;
import com.gym.checkin.domain.CheckinToken;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;

@Service
class IssueCheckinQrTokenService implements IssueCheckinQrTokenUseCase {
    private static final Duration TOKEN_TTL = Duration.ofSeconds(60);
    private static final int NONCE_BYTES = 32;

    private final MemberDirectory memberDirectory;
    private final WriteCheckinTokenPort writeCheckinTokenPort;
    private final CheckinTokenCachePort checkinTokenCachePort;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    IssueCheckinQrTokenService(
            MemberDirectory memberDirectory,
            WriteCheckinTokenPort writeCheckinTokenPort,
            CheckinTokenCachePort checkinTokenCachePort,
            Clock clock
    ) {
        this.memberDirectory = memberDirectory;
        this.writeCheckinTokenPort = writeCheckinTokenPort;
        this.checkinTokenCachePort = checkinTokenCachePort;
        this.clock = clock;
    }

    @Override
    @Transactional
    public CheckinQrTokenView handle(IssueCheckinQrTokenCommand command) {
        MemberRef member = memberDirectory.findRefByCode(command.memberCode())
                .orElseThrow(() -> DomainException.validation("memberCode not found: " + command.memberCode()));

        OffsetDateTime expiresAt = OffsetDateTime.now(clock).plus(TOKEN_TTL);
        String nonce = generateNonce();
        CheckinToken token = CheckinToken.issue(member.id(), nonce, expiresAt);

        writeCheckinTokenPort.save(token);
        checkinTokenCachePort.storeActiveNonce(nonce, TOKEN_TTL);

        return new CheckinQrTokenView(nonce, expiresAt);
    }

    private String generateNonce() {
        byte[] bytes = new byte[NONCE_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
