package com.gym.crm.application.port.in;

import com.gym.crm.application.query.GetCrmResourceQuery;
import com.gym.crm.application.query.SearchCrmTicketsQuery;
import com.gym.crm.application.view.CrmTicketDetail;
import com.gym.shared.api.PageResponse;

public interface QueryCrmTicketUseCase {
    CrmTicketDetail get(GetCrmResourceQuery query);

    PageResponse<CrmTicketDetail> search(SearchCrmTicketsQuery query);
}
