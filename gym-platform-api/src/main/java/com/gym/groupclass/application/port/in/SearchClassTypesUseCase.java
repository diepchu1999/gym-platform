package com.gym.groupclass.application.port.in;

import com.gym.groupclass.application.query.SearchClassTypesQuery;
import com.gym.groupclass.application.view.ClassTypeDetail;
import com.gym.shared.api.PageResponse;

public interface SearchClassTypesUseCase {
    PageResponse<ClassTypeDetail> handle(SearchClassTypesQuery query);
}
