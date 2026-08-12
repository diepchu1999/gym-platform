package com.gym.identity.application.service;

import com.gym.identity.api.UserAccountRef;
import com.gym.identity.application.port.out.MemberIdentityProviderPort;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

class MemberAccountProvisioningServiceTests {
    private static final UUID KEYCLOAK_USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000061");

    private final MemberIdentityProviderPort identityProvider = mock(MemberIdentityProviderPort.class);
    private final MemberAccountPersistenceTransaction persistence = mock(MemberAccountPersistenceTransaction.class);
    private final MemberAccountProvisioningService service = new MemberAccountProvisioningService(
            identityProvider,
            persistence
    );

    @Test
    void returnsCompatibleMemberAccountAfterKeycloakEnsure() {
        UserAccountRef existing = account("MEMBER", "ACTIVE");
        when(identityProvider.ensureMemberUser("MEM-000061", "0901234567", "member@example.com"))
                .thenReturn(KEYCLOAK_USER_ID);
        when(persistence.ensure(KEYCLOAK_USER_ID, "0901234567", "member@example.com"))
                .thenReturn(existing);

        UserAccountRef result = service.ensureMemberAccount(
                "MEM-000061",
                "+84 901 234 567",
                "MEMBER@EXAMPLE.COM"
        );

        assertEquals(existing, result);
    }

    @Test
    void rejectsAKeycloakSubjectAlreadyLinkedToAStaffAccount() {
        when(identityProvider.ensureMemberUser("MEM-000061", "0901234567", "member@example.com"))
                .thenReturn(KEYCLOAK_USER_ID);
        when(persistence.ensure(KEYCLOAK_USER_ID, "0901234567", "member@example.com"))
                .thenReturn(account("STAFF", "ACTIVE"));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.ensureMemberAccount("MEM-000061", "0901234567", "member@example.com")
        );

        assertEquals("Keycloak user is already linked to a non-member account", exception.getMessage());
    }

    @Test
    void persistsANewMemberAccountWithCanonicalLoginIdentifiers() {
        UserAccountRef created = account("MEMBER", "ACTIVE");
        when(identityProvider.ensureMemberUser("MEM-000061", "0901234567", "member@example.com"))
                .thenReturn(KEYCLOAK_USER_ID);
        when(persistence.ensure(KEYCLOAK_USER_ID, "0901234567", "member@example.com"))
                .thenReturn(created);

        UserAccountRef result = service.ensureMemberAccount(
                "MEM-000061",
                "+84 (90) 123-4567",
                "MEMBER@EXAMPLE.COM"
        );

        assertEquals(created, result);
    }

    @Test
    void rejectsMissingEmailBeforeCallingKeycloak() {
        assertThrows(
                DomainException.class,
                () -> service.ensureMemberAccount("MEM-000061", "0901234567", " ")
        );

        org.mockito.Mockito.verify(identityProvider, never()).ensureMemberUser(any(), any(), any());
    }

    private static UserAccountRef account(String type, String status) {
        return new UserAccountRef(
                61L,
                KEYCLOAK_USER_ID,
                type,
                "0901234567",
                "member@example.com",
                status
        );
    }
}
