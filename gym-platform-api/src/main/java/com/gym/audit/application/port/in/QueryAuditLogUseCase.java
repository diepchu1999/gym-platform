package com.gym.audit.application.port.in;

import com.gym.audit.application.query.SearchAuditLogsQuery;
import com.gym.audit.application.view.AuditLogListItem;
import com.gym.shared.api.PageResponse;

public interface QueryAuditLogUseCase {
    PageResponse<AuditLogListItem> search(SearchAuditLogsQuery query);
}
