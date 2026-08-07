package com.gym.privateroom.application.port.in;

import com.gym.privateroom.application.query.GetPrivateRoomQuery;
import com.gym.privateroom.application.view.PrivateRoomDetail;

public interface GetPrivateRoomUseCase {
    PrivateRoomDetail handle(GetPrivateRoomQuery query);
}
