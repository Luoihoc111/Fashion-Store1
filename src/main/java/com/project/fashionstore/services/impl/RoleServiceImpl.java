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
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {
    private static final Set<String> PROTECTED_ROLES = Set.of("ADMIN", "ROLE_ADMIN", "USER", "ROLE_MEMBER");

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;

    @Override
    // Lay danh sach tat ca vai tro (Role) trong he thong
    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }

    @Override
    // Lay danh sach tat ca 15 quyen (Permission) trong he thong
    public List<Permission> getAllPermissions() {
        return permissionRepository.findAll();
    }

    @Override
    @Transactional
    // Tao vai tro (Role) moi va gan danh sach quyen ban dau kem ghi log kiem toan [RBAC_AUDIT]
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
        Role saved = roleRepository.save(role);
        // Ghi log audit: ai tao role nao (goi getCurrentActor() dong 144 va formatPermissions() dong 150)
        log.info("[RBAC_AUDIT] actor={} action=CREATE_ROLE targetRole={} permissions={} at={}",
                getCurrentActor(), saved.getName(), formatPermissions(saved.getPermissions()), LocalDateTime.now());
        return saved;
    }

    @Override
    @Transactional
    // Cap nhat danh sach quyen (Permission) cho 1 Role va ghi log truoc/sau
    public Role updateRolePermissions(Long roleId, List<String> permissionNames) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND, "Không tìm thấy role"));

        Set<String> previousPerms = formatPermissions(role.getPermissions()); // Goi formatPermissions() dong 150
        List<String> upperNames = permissionNames == null ? List.of() :
                permissionNames.stream().map(s -> s.trim().toUpperCase()).toList();
        List<Permission> perms = upperNames.isEmpty() ? List.of() : permissionRepository.findByNameIn(upperNames);
        role.setPermissions(new HashSet<>(perms));
        Role saved = roleRepository.save(role);
        log.info("[RBAC_AUDIT] actor={} action=UPDATE_ROLE_PERMISSIONS targetRole={} before={} after={} at={}",
                getCurrentActor(), saved.getName(), previousPerms, formatPermissions(saved.getPermissions()), LocalDateTime.now());
        return saved;
    }

    @Override
    @Transactional
    // Gan danh sach Role cho 1 nguoi dung va dong bo luon truong role chinh (legacy)
    public User assignRolesToUser(Long userId, List<String> roleNames) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED, "Không tìm thấy người dùng"));

        Set<String> previousRoles = user.getRoles() == null ? Set.of() :
                user.getRoles().stream().map(Role::getName).collect(Collectors.toSet());

        HashSet<Role> assigned = new HashSet<>();
        for (String rName : roleNames) {
            Role r = roleRepository.findByName(rName.trim().toUpperCase())
                    .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND, "Không tìm thấy role: " + rName));
            assigned.add(r);
        }

        user.setRoles(assigned);
        // Giữ đồng bộ trường role chính (legacy)
        assigned.stream().findFirst().ifPresent(user::setRole);
        User saved = userRepository.save(user);
        Set<String> afterRoles = assigned.stream().map(Role::getName).collect(Collectors.toSet());
        // Goi getCurrentActor() o RoleServiceImpl.java (dong 144)
        log.info("[RBAC_AUDIT] actor={} action=ASSIGN_USER_ROLES targetUserId={} targetPhone={} before={} after={} at={}",
                getCurrentActor(), saved.getId(), saved.getPhoneNumber(), previousRoles, afterRoles, LocalDateTime.now());
        return saved;
    }

    @Override
    @Transactional
    // Xoa vai tro (chan xoa 4 role mac dinh PROTECTED_ROLES va chan xoa role dang co user dung)
    public void deleteRole(Long roleId) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND, "Không tìm thấy vai trò"));

        String roleName = role.getName() != null ? role.getName().trim().toUpperCase() : "";
        if (PROTECTED_ROLES.contains(roleName)) {
            throw new AppException(ErrorCode.OPERATION_NOT_ALLOWED, "Không thể xóa vai trò mặc định của hệ thống: " + roleName);
        }

        long usedCount = userRepository.countByRoleId(roleId) + userRepository.countAssignedUsersByRoleId(roleId);
        if (usedCount > 0) {
            throw new AppException(ErrorCode.OPERATION_NOT_ALLOWED, "Vai trò đang được gán cho tài khoản, vui lòng gỡ gán trước khi xóa.");
        }

        role.setPermissions(new HashSet<>());
        roleRepository.save(role);
        roleRepository.delete(role);
        log.info("[RBAC_AUDIT] actor={} action=DELETE_ROLE targetRole={} roleId={} at={}",
                getCurrentActor(), roleName, roleId, LocalDateTime.now());
    }

    // Lay ten/so dien thoai cua Admin dang thuc hien thao tac phan quyen de ghi log
    private String getCurrentActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getName() != null ? auth.getName() : "SYSTEM";
    }

    private Set<String> formatPermissions(Set<Permission> permissions) {
        if (permissions == null) {
            return Set.of();
        }
        return permissions.stream().map(Permission::getName).collect(Collectors.toSet());
    }
}
