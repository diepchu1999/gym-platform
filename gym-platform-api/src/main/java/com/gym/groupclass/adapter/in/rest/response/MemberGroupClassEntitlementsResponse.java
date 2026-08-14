package com.gym.groupclass.adapter.in.rest.response;

import com.gym.groupclass.api.MemberClassPassEntitlementRef;
import com.gym.groupclass.application.view.MemberGroupClassEntitlements;

import java.time.OffsetDateTime;
import java.util.List;

public record MemberGroupClassEntitlementsResponse(
        String memberCode,
        OffsetDateTime asOf,
        List<ClassPassResponse> classPasses,
        TrialResponse trial
) {
    public static MemberGroupClassEntitlementsResponse fromDomain(
            MemberGroupClassEntitlements entitlements
    ) {
        return new MemberGroupClassEntitlementsResponse(
                entitlements.memberCode(),
                entitlements.asOf(),
                entitlements.classPasses().stream().map(ClassPassResponse::from).toList(),
                new TrialResponse(
                        entitlements.trial().status(),
                        entitlements.trial().remainingSessions()
                )
        );
    }

    public record ClassPassResponse(
            String passCode,
            String classTypeCode,
            String classTypeName,
            int totalSessions,
            int remainingSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            String status
    ) {
        private static ClassPassResponse from(MemberClassPassEntitlementRef pass) {
            return new ClassPassResponse(
                    pass.passCode(),
                    pass.classTypeCode(),
                    pass.classTypeName(),
                    pass.totalSessions(),
                    pass.remainingSessions(),
                    pass.validFrom(),
                    pass.validTo(),
                    pass.status()
            );
        }
    }

    public record TrialResponse(String status, int remainingSessions) {
    }
}
