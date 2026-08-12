package com.gym.selfservice.adapter.in.rest.member;

import com.gym.checkin.adapter.in.rest.member.MemberCheckinResponse;
import com.gym.member.adapter.in.rest.member.response.OwnMemberProfileResponse;
import com.gym.membership.adapter.in.rest.member.MemberMembershipResponse;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationConfig;
import tools.jackson.databind.introspect.AnnotatedClass;
import tools.jackson.databind.introspect.ClassIntrospector;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MemberResponseContractTests {
    private static final Set<String> FORBIDDEN_PROPERTIES = Set.of(
            "id", "memberId", "memberCode", "userAccountId", "keycloakUserId", "sub",
            "cccd", "maskedCccd", "frontImageKey", "backImageKey", "studentCardImageKey",
            "crmNotes", "careNotes", "internalTickets", "auditSnapshot", "costPrice",
            "providerTransaction", "providerTransactionId", "roles", "permissions",
            "employeeCode", "staffEmail", "staffPhone", "deviceId", "membershipId"
    );
    private static final List<Class<?>> MEMBER_RESPONSE_TYPES = List.of(
            OwnMemberProfileResponse.class,
            MemberMembershipResponse.class,
            MemberCheckinResponse.class,
            MemberBookingResponse.class,
            MemberBookingResponse.ServiceResponse.class,
            MemberEntitlementsResponse.class,
            MemberEntitlementsResponse.GroupClassPassResponse.class,
            MemberEntitlementsResponse.PtSessionPassResponse.class,
            MemberEntitlementsResponse.PrivateRoomQuotaResponse.class,
            MemberEntitlementsResponse.MassageQuotaResponse.class
    );

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void jacksonVisiblePropertiesExcludeTheMemberDenylist() {
        for (Class<?> responseType : MEMBER_RESPONSE_TYPES) {
            Set<String> properties = jacksonProperties(responseType);
            assertTrue(
                    properties.stream().noneMatch(FORBIDDEN_PROPERTIES::contains),
                    () -> responseType.getName() + " exposes forbidden properties: " + properties
            );
        }
    }

    private Set<String> jacksonProperties(Class<?> responseType) {
        SerializationConfig config = objectMapper.serializationConfig();
        JavaType type = objectMapper.constructType(responseType);
        ClassIntrospector introspector = config.classIntrospectorInstance().forOperation(config);
        AnnotatedClass annotated = introspector.introspectClassAnnotations(type);
        BeanDescription description = introspector.introspectForSerialization(type, annotated);
        return description.findProperties().stream()
                .map(property -> property.getName())
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }
}
