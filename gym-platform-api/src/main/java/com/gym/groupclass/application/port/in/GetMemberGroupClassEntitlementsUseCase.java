package com.gym.groupclass.application.port.in;

import com.gym.groupclass.application.query.GetMemberGroupClassEntitlementsQuery;
import com.gym.groupclass.application.view.MemberGroupClassEntitlements;

public interface GetMemberGroupClassEntitlementsUseCase {
    MemberGroupClassEntitlements handle(GetMemberGroupClassEntitlementsQuery query);
}
