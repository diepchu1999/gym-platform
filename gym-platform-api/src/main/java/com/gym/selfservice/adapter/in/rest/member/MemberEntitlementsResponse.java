package com.gym.selfservice.adapter.in.rest.member;

import com.gym.groupclass.api.MemberClassPassEntitlementRef;
import com.gym.massage.api.MemberMassageEntitlementRef;
import com.gym.privateroom.api.MemberPrivateRoomEntitlementRef;
import com.gym.pt.api.MemberPtPassEntitlementRef;
import com.gym.selfservice.application.view.MemberEntitlementsView;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record MemberEntitlementsResponse(
        List<GroupClassPassResponse> groupClassPasses,
        List<PtSessionPassResponse> ptSessionPasses,
        PrivateRoomQuotaResponse privateRoomQuota,
        MassageQuotaResponse massageQuota
) {
    static MemberEntitlementsResponse from(MemberEntitlementsView entitlements) {
        return new MemberEntitlementsResponse(
                entitlements.groupClassPasses().stream()
                        .map(GroupClassPassResponse::from)
                        .toList(),
                entitlements.ptSessionPasses().stream()
                        .map(PtSessionPassResponse::from)
                        .toList(),
                PrivateRoomQuotaResponse.from(entitlements.privateRoomQuota()),
                MassageQuotaResponse.from(entitlements.massageQuota())
        );
    }

    public record GroupClassPassResponse(
            String passCode,
            String classTypeCode,
            String classTypeName,
            int totalSessions,
            int remainingSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            String status
    ) {
        static GroupClassPassResponse from(MemberClassPassEntitlementRef pass) {
            return new GroupClassPassResponse(
                    pass.passCode(), pass.classTypeCode(), pass.classTypeName(),
                    pass.totalSessions(), pass.remainingSessions(), pass.validFrom(),
                    pass.validTo(), pass.status()
            );
        }
    }

    public record PtSessionPassResponse(
            String passCode,
            String trainerTierCode,
            String trainerTierName,
            int totalSessions,
            int remainingSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            String status
    ) {
        static PtSessionPassResponse from(MemberPtPassEntitlementRef pass) {
            return new PtSessionPassResponse(
                    pass.passCode(), pass.trainerTierCode(), pass.trainerTierName(),
                    pass.totalSessions(), pass.remainingSessions(), pass.validFrom(),
                    pass.validTo(), pass.status()
            );
        }
    }

    public record PrivateRoomQuotaResponse(
            boolean vip,
            LocalDate month,
            int totalMinutes,
            int usedMinutes,
            int reservedMinutes,
            int remainingMinutes
    ) {
        static PrivateRoomQuotaResponse from(MemberPrivateRoomEntitlementRef quota) {
            return new PrivateRoomQuotaResponse(
                    quota.vip(), quota.month(), quota.totalMinutes(), quota.usedMinutes(),
                    quota.reservedMinutes(), quota.remainingMinutes()
            );
        }
    }

    public record MassageQuotaResponse(
            boolean vip,
            LocalDate weekStart,
            int totalFreeSessions,
            int usedFreeSessions,
            int remainingFreeSessions
    ) {
        static MassageQuotaResponse from(MemberMassageEntitlementRef quota) {
            return new MassageQuotaResponse(
                    quota.vip(), quota.weekStart(), quota.totalFreeSessions(),
                    quota.usedFreeSessions(), quota.remainingFreeSessions()
            );
        }
    }
}
