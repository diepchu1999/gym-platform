package com.gym.checkin.application.query;

import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.validation.Validations;

public record ListBranchCheckinsQuery(
        String branchCode,
        int page,
        int size
) implements Paged {
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    public static ListBranchCheckinsQuery from(String branchCode, Integer page, Integer size) {
        PageParams pageParams = PageParams.normalize(page, size, DEFAULT_SIZE, MAX_SIZE);
        return new ListBranchCheckinsQuery(
                Validations.requireText(branchCode, "branchCode"),
                pageParams.page(),
                pageParams.size()
        );
    }
}
