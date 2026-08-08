package com.gym.massage.application.port.in;

import com.gym.massage.application.query.GetMassageServiceQuery;
import com.gym.massage.application.query.SearchMassageServicesQuery;
import com.gym.massage.application.view.MassageServiceDetail;
import com.gym.shared.api.PageResponse;

public interface QueryMassageServiceUseCase {
    MassageServiceDetail get(GetMassageServiceQuery query);

    PageResponse<MassageServiceDetail> search(SearchMassageServicesQuery query);
}
