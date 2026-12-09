package com.project.fashionstore.services.impl;

import com.project.fashionstore.dtos.RoleDTO;
import com.project.fashionstore.entity.Permission;
import com.project.fashionstore.entity.Role;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.repositories.PermissionRepository;
import com.project.fashionstore.repositories.RoleRepository;
import com.project.fashionstore.repositories.UserRepository;
import com.project.fashionstore.services.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;

    @Override
    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }

    @Override
    public List<Permission> getAllPermissions() {
        return permissionRepository.findAll();
    }

    @Override
    @Transactional
    public Role createRole(RoleDTO roleDTO) {
        String name = roleDTO.getName().trim().toUpperCase();
        if (roleRepository.findByName(name).isPresent()) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT, "Role đã tồn tại: " + name);
        }

        Role role = Role.builder().name(name).build();
        if (roleDTO.getPermissionNames() != null && !roleDTO.getPermissionNames().isEmpty()) {
            List<String> upperNames = roleDTO.getPermissionNames().stream()
                    .map(s -> s.trim().toUpperCase())
                    .toList();
            List<Permission> perms = permissionRepository.findByNameIn(upperNames);
            role.setPermissions(new HashSet<>(perms));
        }
        return roleRepository.save(role);
    }

    @Override
    @Transactional
    public Role updateRolePermissions(Long roleId, List<String> permissionNames) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND, "Không tìm thấy role"));

        List<String> upperNames = permissionNames == null ? List.of() :
                permissionNames.stream().map(s -> s.trim().toUpperCase()).toList();
        List<Permission> perms = upperNames.isEmpty() ? List.of() : permissionRepository.findByNameIn(upperNames);
        role.setPermissions(new HashSet<>(perms));
        return roleRepository.save(role);
    }

    @Override
    @Transactional
    public User assignRolesToUser(Long userId, List<String> roleNames) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED, "Không tìm thấy người dùng"));

        HashSet<Role> assigned = new HashSet<>();
        for (String rName : roleNames) {
            Role r = roleRepository.findByName(rName.trim().toUpperCase())
                    .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND, "Không tìm thấy role: " + rName));
            assigned.add(r);
        }

        user.setRoles(assigned);
        // Giữ đồng bộ trường role chính (legacy)
        assigned.stream().findFirst().ifPresent(user::setRole);
        return userRepository.save(user);
    }
}
