package com.gym.groupclass.application.port.in;

import com.gym.groupclass.application.query.GetClassSessionQuery;
import com.gym.groupclass.application.view.ClassSessionDetail;

public interface GetClassSessionUseCase {
    ClassSessionDetail handle(GetClassSessionQuery query);
}
