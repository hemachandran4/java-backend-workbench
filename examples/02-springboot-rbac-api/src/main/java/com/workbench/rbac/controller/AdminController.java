package com.workbench.rbac.controller;

import com.workbench.rbac.dto.RoleResponse;
import com.workbench.rbac.dto.UpdateUserRolesRequest;
import com.workbench.rbac.dto.UserResponse;
import com.workbench.rbac.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Also protected at URL level in SecurityConfig: /api/admin/** requires ROLE_ADMIN.
 * Method-level annotations add defense-in-depth using fine-grained permissions.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('USER_READ')")
    public List<UserResponse> listUsers() {
        return adminService.listUsers();
    }

    @GetMapping("/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public List<RoleResponse> listRoles() {
        return adminService.listRoles();
    }

    @PutMapping("/users/{id}/roles")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public UserResponse updateUserRoles(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRolesRequest request
    ) {
        return adminService.updateUserRoles(id, request);
    }
}
