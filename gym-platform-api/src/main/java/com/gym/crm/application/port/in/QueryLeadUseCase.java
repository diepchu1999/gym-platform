package com.gym.crm.application.port.in;

import com.gym.crm.application.query.GetCrmResourceQuery;
import com.gym.crm.application.query.SearchLeadsQuery;
import com.gym.crm.application.view.LeadDetail;
import com.gym.shared.api.PageResponse;

public interface QueryLeadUseCase {
    LeadDetail get(GetCrmResourceQuery query);

    PageResponse<LeadDetail> search(SearchLeadsQuery query);
}
