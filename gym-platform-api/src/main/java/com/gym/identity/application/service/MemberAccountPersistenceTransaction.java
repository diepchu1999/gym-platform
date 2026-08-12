package com.gym.identity.application.service;

import com.gym.identity.api.UserAccountRef;
import com.gym.identity.application.port.out.ReadUserAccountPort;
import com.gym.identity.application.port.out.WriteUserAccountPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
class MemberAccountPersistenceTransaction {
    private static final String MEMBER_ACCOUNT_TYPE = "MEMBER";

    private final ReadUserAccountPort readUserAccountPort;
    private final WriteUserAccountPort writeUserAccountPort;

    MemberAccountPersistenceTransaction(
            ReadUserAccountPort readUserAccountPort,
            WriteUserAccountPort writeUserAccountPort
    ) {
        this.readUserAccountPort = readUserAccountPort;
        this.writeUserAccountPort = writeUserAccountPort;
    }

    @Transactional
    UserAccountRef ensure(UUID keycloakUserId, String username, String email) {
        return readUserAccountPort.findByKeycloakUserId(keycloakUserId)
                .orElseGet(() -> writeUserAccountPort.ensureMemberAccount(
                        new WriteUserAccountPort.NewUserAccount(
                                keycloakUserId,
                                MEMBER_ACCOUNT_TYPE,
                                username,
                                email
                        )
                ));
    }
}
