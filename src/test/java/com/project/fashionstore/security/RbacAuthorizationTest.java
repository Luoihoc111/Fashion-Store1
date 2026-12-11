package com.project.fashionstore.security;

import com.project.fashionstore.controllers.RoleController;
import com.project.fashionstore.dtos.AssignUserRolesDTO;
import com.project.fashionstore.dtos.RoleDTO;
import com.project.fashionstore.entity.Permission;
import com.project.fashionstore.entity.Role;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.services.RoleService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(RbacAuthorizationTest.TestConfig.class)
class RbacAuthorizationTest {

    @Configuration
    @EnableMethodSecurity
    @Import(RoleController.class)
    static class TestConfig {
        @Bean
        RoleService roleService() {
            return Mockito.mock(RoleService.class);
        }
    }

    @Autowired
    private RoleController roleController;

    @Autowired
    private RoleService roleService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(User user) {
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void userAuthorities_combinesMultiRolesAndPermissionsWithoutDuplicates() {
        Permission pCreate = Permission.builder().id(1L).name("PRODUCT_CREATE").build();
        Permission pOrderView = Permission.builder().id(2L).name("ORDER_VIEW_ALL").build();

        Role catalogStaff = Role.builder().id(2L).name("STAFF").permissions(Set.of(pCreate)).build();
        Role orderAuditor = Role.builder().id(4L).name("AUDITOR").permissions(Set.of(pCreate, pOrderView)).build();

        User user = User.builder()
                .id(10L)
                .phoneNumber("0901112233")
                .role(catalogStaff)
                .roles(Set.of(catalogStaff, orderAuditor))
                .build();

        Set<String> authNames = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        assertTrue(authNames.contains("ROLE_STAFF"));
        assertTrue(authNames.contains("ROLE_AUDITOR"));
        assertTrue(authNames.contains("PRODUCT_CREATE"));
        assertTrue(authNames.contains("ORDER_VIEW_ALL"));
        assertFalse(authNames.contains("ROLE_MANAGE"));
    }

    @Test
    void roleEndpoints_denyRegularUserAndStaffWithoutRoleManagePermission() {
        User regularUser = User.builder()
                .id(1L)
                .phoneNumber("0900000001")
                .role(Role.builder().id(1L).name("USER").permissions(Set.of()).build())
                .build();
        authenticateAs(regularUser);

        assertThrows(AccessDeniedException.class, () -> roleController.getAllRoles());
        assertThrows(AccessDeniedException.class, () -> roleController.getAllPermissions());
        assertThrows(AccessDeniedException.class, () ->
                roleController.createRole(RoleDTO.builder().name("HACKER").build()));
        assertThrows(AccessDeniedException.class, () ->
                roleController.deleteRole(4L));
        assertThrows(AccessDeniedException.class, () ->
                roleController.assignRolesToUser(1L, AssignUserRolesDTO.builder().roleNames(List.of("ADMIN")).build()));

        // MANAGER has PRODUCT_CREATE but NOT ROLE_MANAGE -> still denied
        User managerUser = User.builder()
                .id(2L)
                .phoneNumber("0900000003")
                .role(Role.builder()
                        .id(2L)
                        .name("MANAGER")
                        .permissions(Set.of(Permission.builder().name("PRODUCT_CREATE").build()))
                        .build())
                .build();
        authenticateAs(managerUser);

        assertThrows(AccessDeniedException.class, () -> roleController.getAllRoles());
        assertThrows(AccessDeniedException.class, () ->
                roleController.updateRolePermissions(2L, List.of("ROLE_MANAGE")));
        assertThrows(AccessDeniedException.class, () ->
                roleController.deleteRole(2L));
    }

    @Test
    void roleEndpoints_allowUserWithRoleManagePermission() {
        Role adminRole = Role.builder()
                .id(3L)
                .name("ADMIN")
                .permissions(Set.of(Permission.builder().id(15L).name("ROLE_MANAGE").build()))
                .build();
        User adminUser = User.builder()
                .id(16L)
                .phoneNumber("0900000002")
                .role(adminRole)
                .roles(Set.of(adminRole))
                .build();
        authenticateAs(adminUser);

        when(roleService.getAllRoles()).thenReturn(List.of(adminRole));
        when(roleService.createRole(any(RoleDTO.class)))
                .thenReturn(Role.builder().id(5L).name("MANAGER").build());
        when(roleService.assignRolesToUser(eq(1L), eq(List.of("MANAGER"))))
                .thenReturn(User.builder().id(1L).phoneNumber("0900000001").role(adminRole).build());

        assertEquals(200, roleController.getAllRoles().getStatusCode().value());
        assertEquals(200, roleController.createRole(RoleDTO.builder().name("MANAGER").build()).getStatusCode().value());
        assertEquals(200, roleController.assignRolesToUser(1L, AssignUserRolesDTO.builder().roleNames(List.of("MANAGER")).build()).getStatusCode().value());
        assertEquals(200, roleController.deleteRole(5L).getStatusCode().value());
    }
}
