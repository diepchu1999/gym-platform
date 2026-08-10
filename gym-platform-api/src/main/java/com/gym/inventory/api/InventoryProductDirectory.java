package com.gym.inventory.api;

import java.util.Collection;
import java.util.List;

public interface InventoryProductDirectory {
    List<InventoryProductRef> findRefsByIds(Collection<Long> productIds);
}
