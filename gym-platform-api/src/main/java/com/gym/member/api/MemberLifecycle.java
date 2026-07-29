package com.gym.member.api;

public interface MemberLifecycle {
    void markKycPending(long memberId);

    void markKycApproved(long memberId);

    void markActiveOnMembershipActivation(long memberId);

    void markStudentVerified(long memberId);
}
