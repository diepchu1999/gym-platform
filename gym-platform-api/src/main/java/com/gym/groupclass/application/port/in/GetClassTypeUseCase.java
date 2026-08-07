package com.gym.groupclass.application.port.in;

import com.gym.groupclass.application.query.GetClassTypeQuery;
import com.gym.groupclass.application.view.ClassTypeDetail;

public interface GetClassTypeUseCase {
    ClassTypeDetail handle(GetClassTypeQuery query);
}
