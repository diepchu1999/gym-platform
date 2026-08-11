package com.gym.crm.application.port.in;

import com.gym.crm.application.query.GetCrmResourceQuery;
import com.gym.crm.application.query.SearchCareNotesQuery;
import com.gym.crm.application.query.SearchCareTasksQuery;
import com.gym.crm.application.view.CareNoteDetail;
import com.gym.crm.application.view.CareTaskDetail;
import com.gym.shared.api.PageResponse;

public interface QueryCareUseCase {
    CareTaskDetail getTask(GetCrmResourceQuery query);

    PageResponse<CareTaskDetail> searchTasks(SearchCareTasksQuery query);

    PageResponse<CareNoteDetail> searchNotes(SearchCareNotesQuery query);
}
