package com.workbench.rbac.config;

import com.workbench.rbac.domain.Document;
import com.workbench.rbac.domain.Permission;
import com.workbench.rbac.domain.Role;
import com.workbench.rbac.domain.User;
import com.workbench.rbac.repository.DocumentRepository;
import com.workbench.rbac.repository.PermissionRepository;
import com.workbench.rbac.repository.RoleRepository;
import com.workbench.rbac.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Seeds permissions, roles, demo users, and sample documents on startup so you can
 * test RBAC immediately without manual SQL setup.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            PermissionRepository permissionRepository,
            RoleRepository roleRepository,
            UserRepository userRepository,
            DocumentRepository documentRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.documentRepository = documentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (roleRepository.count() > 0) {
            return;
        }

        Permission docRead = permissionRepository.save(new Permission("DOCUMENT_READ", "Read documents"));
        Permission docWrite = permissionRepository.save(new Permission("DOCUMENT_WRITE", "Create and edit own documents"));
        Permission docDelete = permissionRepository.save(new Permission("DOCUMENT_DELETE", "Delete any document"));
        Permission userRead = permissionRepository.save(new Permission("USER_READ", "View user accounts"));
        Permission userManage = permissionRepository.save(new Permission("USER_MANAGE", "Assign or change user roles"));

        Role viewerRole = roleRepository.save(new Role(
                "VIEWER",
                "Read-only access to published documents",
                Set.of(docRead)
        ));
        Role editorRole = roleRepository.save(new Role(
                "EDITOR",
                "Can read all documents and create/edit their own documents",
                Set.of(docRead, docWrite)
        ));
        Role adminRole = roleRepository.save(new Role(
                "ADMIN",
                "Full access to documents and user/role administration",
                Set.of(docRead, docWrite, docDelete, userRead, userManage)
        ));

        User admin = userRepository.save(new User(
                "admin",
                "admin@example.com",
                passwordEncoder.encode("Admin123!"),
                Set.of(adminRole)
        ));
        User editor = userRepository.save(new User(
                "editor",
                "editor@example.com",
                passwordEncoder.encode("Editor123!"),
                Set.of(editorRole)
        ));
        userRepository.save(new User(
                "viewer",
                "viewer@example.com",
                passwordEncoder.encode("Viewer123!"),
                Set.of(viewerRole)
        ));

        documentRepository.save(new Document(
                "Welcome to RBAC Workbench",
                "This published guide is visible to anyone with DOCUMENT_READ permission.",
                true,
                admin
        ));
        documentRepository.save(new Document(
                "Spring Security Filter Chain Notes",
                "Published article owned by editor. Editors can update their own docs; admins can update any doc.",
                true,
                editor
        ));
        documentRepository.save(new Document(
                "Draft: Upcoming Architecture Roadmap",
                "Unpublished draft owned by editor. Viewers cannot see this document.",
                false,
                editor
        ));

        log.info("Seeded RBAC demo data: users=[admin, editor, viewer], roles=[ADMIN, EDITOR, VIEWER]");
    }
}
