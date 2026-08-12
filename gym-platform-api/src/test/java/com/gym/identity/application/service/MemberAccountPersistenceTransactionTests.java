package com.gym.identity.application.service;

import com.gym.identity.api.UserAccountRef;
import com.gym.identity.application.port.out.ReadUserAccountPort;
import com.gym.identity.application.port.out.WriteUserAccountPort;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MemberAccountPersistenceTransactionTests {
    private static final UUID KEYCLOAK_USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000061");

    private final ReadUserAccountPort reader = mock(ReadUserAccountPort.class);
    private final WriteUserAccountPort writer = mock(WriteUserAccountPort.class);
    private final MemberAccountPersistenceTransaction transaction = new MemberAccountPersistenceTransaction(
            reader,
            writer
    );

    @Test
    void reusesExistingAccountWithoutWritingAnotherRow() {
        UserAccountRef existing = account();
        when(reader.findByKeycloakUserId(KEYCLOAK_USER_ID)).thenReturn(Optional.of(existing));

        assertEquals(existing, transaction.ensure(KEYCLOAK_USER_ID, "0901234567", "member@example.com"));

        verify(writer, never()).ensureMemberAccount(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void insertsMemberAccountWhenSubjectHasNotBeenPersisted() {
        UserAccountRef created = account();
        WriteUserAccountPort.NewUserAccount expected = new WriteUserAccountPort.NewUserAccount(
                KEYCLOAK_USER_ID,
                "MEMBER",
                "0901234567",
                "member@example.com"
        );
        when(reader.findByKeycloakUserId(KEYCLOAK_USER_ID)).thenReturn(Optional.empty());
        when(writer.ensureMemberAccount(expected)).thenReturn(created);

        assertEquals(created, transaction.ensure(KEYCLOAK_USER_ID, "0901234567", "member@example.com"));

        verify(writer).ensureMemberAccount(expected);
    }

    private static UserAccountRef account() {
        return new UserAccountRef(
                61L,
                KEYCLOAK_USER_ID,
                "MEMBER",
                "0901234567",
                "member@example.com",
                "ACTIVE"
        );
    }
}
