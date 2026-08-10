package com.gym.groupclass.application.port.in;

import com.gym.groupclass.application.query.SearchClassSessionsQuery;
import com.gym.groupclass.application.view.ClassSessionDetail;
import com.gym.shared.api.PageResponse;

public interface SearchClassSessionsUseCase {
    PageResponse<ClassSessionDetail> handle(SearchClassSessionsQuery query);
}
