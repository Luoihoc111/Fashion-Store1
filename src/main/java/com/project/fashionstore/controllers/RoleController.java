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

    // Lay danh sach tat ca vai tro kem quyen han (can quyen ROLE_MANAGE)
    @GetMapping("")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ResponseEntity<List<Role>> getAllRoles() {
        return ResponseEntity.ok(roleService.getAllRoles()); // Goi getAllRoles() o RoleServiceImpl.java (dong 38)
    }

    // Lay danh sach 15 quyen (Permission) cua he thong
    @GetMapping("/admin/permissions")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ResponseEntity<List<Permission>> getAllPermissions() {
        return ResponseEntity.ok(roleService.getAllPermissions()); // Goi getAllPermissions() o RoleServiceImpl.java (dong 44)
    }

    // Tao Role moi
    @PostMapping("/admin/create")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ResponseEntity<ResponseObject> createRole(@Valid @RequestBody RoleDTO roleDTO) {
        Role role = roleService.createRole(roleDTO); // Goi createRole() o RoleServiceImpl.java (dong 51)
        return ResponseEntity.ok(new ResponseObject("Tạo role thành công", HttpStatus.CREATED, role));
    }

    // Bat/tat danh sach quyen cho 1 Role
    @PutMapping("/admin/{roleId}/permissions")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ResponseEntity<ResponseObject> updateRolePermissions(
            @PathVariable Long roleId,
            @RequestBody List<String> permissionNames
    ) {
        Role role = roleService.updateRolePermissions(roleId, permissionNames); // Goi updateRolePermissions() o RoleServiceImpl.java (dong 74)
        return ResponseEntity.ok(new ResponseObject("Cập nhật quyền cho role thành công", HttpStatus.OK, role));
    }

    // Gan Role cho 1 nguoi dung
    @PutMapping("/admin/users/{userId}/roles")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ResponseEntity<ResponseObject> assignRolesToUser(
            @PathVariable Long userId,
            @Valid @RequestBody AssignUserRolesDTO dto
    ) {
        User updated = roleService.assignRolesToUser(userId, dto.getRoleNames()); // Goi assignRolesToUser() o RoleServiceImpl.java (dong 92)
        return ResponseEntity.ok(new ResponseObject("Gán vai trò cho người dùng thành công", HttpStatus.OK, UserResponse.fromUser(updated)));
    }

    // Xoa 1 Role tuy chinh
    @DeleteMapping("/admin/{roleId}")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ResponseEntity<ResponseObject> deleteRole(@PathVariable Long roleId) {
        roleService.deleteRole(roleId); // Goi deleteRole() o RoleServiceImpl.java (dong 120)
        return ResponseEntity.ok(new ResponseObject("Đã xóa vai trò thành công", HttpStatus.OK, null));
    }
}
