package com.project.fashionstore.services;

import com.project.fashionstore.dtos.RoleDTO;
import com.project.fashionstore.entity.Permission;
import com.project.fashionstore.entity.Role;
import com.project.fashionstore.entity.User;

import java.util.List;

public interface RoleService {
    List<Role> getAllRoles();
    List<Permission> getAllPermissions();
    Role createRole(RoleDTO roleDTO);
    Role updateRolePermissions(Long roleId, List<String> permissionNames);
    User assignRolesToUser(Long userId, List<String> roleNames);
    void deleteRole(Long roleId);
}
