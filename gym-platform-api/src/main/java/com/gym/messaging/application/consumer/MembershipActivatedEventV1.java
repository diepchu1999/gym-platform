package com.gym.messaging.application.consumer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.OffsetDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
record MembershipActivatedEventV1(
        int eventVersion,
        String membershipCode,
        String memberCode,
        String packagePlanCode,
        String contractCode,
        String saleBranchCode,
        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo
) {
    MembershipActivatedEventV1 {
        EventContractValidations.requireVersionOne(eventVersion);
        membershipCode = EventContractValidations.requireText(membershipCode, "membershipCode");
        memberCode = EventContractValidations.requireText(memberCode, "memberCode");
        packagePlanCode = EventContractValidations.requireText(packagePlanCode, "packagePlanCode");
        contractCode = EventContractValidations.requireText(contractCode, "contractCode");
        saleBranchCode = EventContractValidations.requireText(saleBranchCode, "saleBranchCode");
        EventContractValidations.requirePeriod(effectiveFrom, effectiveTo);
    }
}
