package com.gym.privateroom.application.port.in;

import com.gym.privateroom.application.query.SearchPrivateRoomsQuery;
import com.gym.privateroom.application.view.PrivateRoomDetail;
import com.gym.shared.api.PageResponse;

public interface SearchPrivateRoomsUseCase {
    PageResponse<PrivateRoomDetail> handle(SearchPrivateRoomsQuery query);
}
