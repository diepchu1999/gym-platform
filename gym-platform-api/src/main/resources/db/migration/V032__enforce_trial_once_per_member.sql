-- BR-007: a member can use the trial package only once in their lifetime.
CREATE UNIQUE INDEX ux_trial_member_once
    ON kyc.trial_usage(member_id);
