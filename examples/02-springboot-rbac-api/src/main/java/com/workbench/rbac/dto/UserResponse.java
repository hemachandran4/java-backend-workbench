package com.workbench.rbac.dto;

import com.workbench.rbac.domain.Permission;
import com.workbench.rbac.domain.Role;
import com.workbench.rbac.domain.User;

import java.time.Instant;
import java.util.List;

public record UserResponse(
        Long id,
        String username,
        String email,
        boolean enabled,
        Instant createdAt,
        List<String> roles,
        List<String> permissions
) {
    public static UserResponse from(User user) {
        List<String> roleNames = user.getRoles().stream()
                .map(Role::getName)
                .sorted()
                .toList();

        List<String> permissionNames = user.getRoles().stream()
                .flatMap(role -> role.getPermissions().stream())
                .map(Permission::getName)
                .distinct()
                .sorted()
                .toList();

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.isEnabled(),
                user.getCreatedAt(),
                roleNames,
                permissionNames
        );
    }
}
