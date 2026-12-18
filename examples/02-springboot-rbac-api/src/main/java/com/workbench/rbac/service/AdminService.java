package com.workbench.rbac.service;

import com.workbench.rbac.domain.Role;
import com.workbench.rbac.domain.User;
import com.workbench.rbac.dto.RoleResponse;
import com.workbench.rbac.dto.UpdateUserRolesRequest;
import com.workbench.rbac.dto.UserResponse;
import com.workbench.rbac.exception.ResourceNotFoundException;
import com.workbench.rbac.repository.RoleRepository;
import com.workbench.rbac.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public AdminService(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return userRepository.findAll(Sort.by("username")).stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return roleRepository.findAll(Sort.by("name")).stream()
                .map(RoleResponse::from)
                .toList();
    }

    @Transactional
    public UserResponse updateUserRoles(Long userId, UpdateUserRolesRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        Set<String> requestedRoleNames = request.roles().stream()
                .map(name -> name.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());

        Set<Role> resolvedRoles = roleRepository.findByNameIn(requestedRoleNames);
        if (resolvedRoles.size() != requestedRoleNames.size()) {
            Set<String> foundNames = resolvedRoles.stream().map(Role::getName).collect(Collectors.toSet());
            Set<String> missing = requestedRoleNames.stream()
                    .filter(name -> !foundNames.contains(name))
                    .collect(Collectors.toSet());
            throw new IllegalArgumentException("Unknown role(s): " + missing);
        }

        user.setRoles(resolvedRoles);
        return UserResponse.from(userRepository.save(user));
    }
}
