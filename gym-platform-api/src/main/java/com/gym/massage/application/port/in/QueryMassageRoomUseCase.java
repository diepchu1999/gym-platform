package com.gym.massage.application.port.in;

import com.gym.massage.application.query.GetMassageRoomQuery;
import com.gym.massage.application.query.SearchMassageRoomsQuery;
import com.gym.massage.application.view.MassageRoomDetail;
import com.gym.shared.api.PageResponse;

public interface QueryMassageRoomUseCase {
    MassageRoomDetail get(GetMassageRoomQuery query);

    PageResponse<MassageRoomDetail> search(SearchMassageRoomsQuery query);
}
