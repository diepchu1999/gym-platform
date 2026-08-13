package com.gym.identity.api;

import java.util.Collection;
import java.util.List;

public interface RolePermissionDirectory {
    boolean roleHasPermission(long roleId, String permissionCode);

    List<RolePermissionRef> findPermissionRefsByRoleIds(Collection<Long> roleIds);
}
