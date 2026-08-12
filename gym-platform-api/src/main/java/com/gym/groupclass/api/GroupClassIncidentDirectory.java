package com.gym.groupclass.api;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface GroupClassIncidentDirectory {
    Optional<GroupClassIncidentRef> findByCode(String incidentCode);

    List<GroupClassIncidentRef> findByCodes(Collection<String> incidentCodes);
}
