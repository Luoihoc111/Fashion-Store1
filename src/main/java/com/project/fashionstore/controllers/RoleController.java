package com.project.fashionstore.controllers;

import com.project.fashionstore.dtos.AssignUserRolesDTO;
import com.project.fashionstore.dtos.RoleDTO;
import com.project.fashionstore.entity.Permission;
import com.project.fashionstore.entity.Role;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.responses.ResponseObject;
import com.project.fashionstore.responses.UserResponse;
import com.project.fashionstore.services.RoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("${api.prefix}/roles")
@RequiredArgsConstructor
public class RoleController {
    private final RoleService roleService;

    @GetMapping("")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ResponseEntity<List<Role>> getAllRoles() {
        return ResponseEntity.ok(roleService.getAllRoles());
    }

    @GetMapping("/admin/permissions")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ResponseEntity<List<Permission>> getAllPermissions() {
        return ResponseEntity.ok(roleService.getAllPermissions());
    }

    @PostMapping("/admin/create")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ResponseEntity<ResponseObject> createRole(@Valid @RequestBody RoleDTO roleDTO) {
        Role role = roleService.createRole(roleDTO);
        return ResponseEntity.ok(new ResponseObject("Tạo role thành công", HttpStatus.CREATED, role));
    }

    @PutMapping("/admin/{roleId}/permissions")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ResponseEntity<ResponseObject> updateRolePermissions(
            @PathVariable Long roleId,
            @RequestBody List<String> permissionNames
    ) {
        Role role = roleService.updateRolePermissions(roleId, permissionNames);
        return ResponseEntity.ok(new ResponseObject("Cập nhật quyền cho role thành công", HttpStatus.OK, role));
    }

    @PutMapping("/admin/users/{userId}/roles")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ResponseEntity<ResponseObject> assignRolesToUser(
            @PathVariable Long userId,
            @Valid @RequestBody AssignUserRolesDTO dto
    ) {
        User updated = roleService.assignRolesToUser(userId, dto.getRoleNames());
        return ResponseEntity.ok(new ResponseObject("Gán vai trò cho người dùng thành công", HttpStatus.OK, UserResponse.fromUser(updated)));
    }

    @DeleteMapping("/admin/{roleId}")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ResponseEntity<ResponseObject> deleteRole(@PathVariable Long roleId) {
        roleService.deleteRole(roleId);
        return ResponseEntity.ok(new ResponseObject("Đã xóa vai trò thành công", HttpStatus.OK, null));
    }
}
