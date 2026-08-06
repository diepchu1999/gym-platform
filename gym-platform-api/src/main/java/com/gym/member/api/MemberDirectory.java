package com.gym.member.api;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MemberDirectory {
    boolean existsById(long id);

    Optional<MemberRef> findRefById(long id);

    Optional<MemberRef> findRefByCode(String code);

    List<MemberRef> findRefsByIds(Collection<Long> ids);
}
