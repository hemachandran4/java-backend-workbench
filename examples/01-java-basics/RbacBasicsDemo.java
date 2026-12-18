import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A minimal Role-Based Access Control (RBAC) engine in pure Java.
 *
 * Notice the separation:
 *   User -> has Roles -> each Role grants Permissions
 *
 * Spring Security applies this exact same idea at scale using GrantedAuthority.
 */
public class RbacBasicsDemo {

    enum Permission {
        DOCUMENT_READ,
        DOCUMENT_WRITE,
        DOCUMENT_DELETE,
        USER_MANAGE
    }

    enum Role {
        VIEWER,
        EDITOR,
        ADMIN
    }

    record User(String username, Set<Role> roles) {}

    record Document(Long id, String title, String ownerUsername) {}

    // Maps each role to the permissions it grants
    private static final Map<Role, Set<Permission>> ROLE_PERMISSIONS = Map.of(
            Role.VIEWER, Set.of(Permission.DOCUMENT_READ),
            Role.EDITOR, Set.of(Permission.DOCUMENT_READ, Permission.DOCUMENT_WRITE),
            Role.ADMIN, Set.of(
                    Permission.DOCUMENT_READ,
                    Permission.DOCUMENT_WRITE,
                    Permission.DOCUMENT_DELETE,
                    Permission.USER_MANAGE
            )
    );

    public static void main(String[] args) {
        User viewer = new User("viewer", Set.of(Role.VIEWER));
        User editor = new User("editor", Set.of(Role.EDITOR));
        User admin = new User("admin", Set.of(Role.ADMIN));

        Document editorDoc = new Document(1L, "Spring Security Notes", "editor");
        Document adminDoc = new Document(2L, "Internal Runbook", "admin");

        System.out.println("=== Permission-Based Checks ===");
        check("viewer READ", hasPermission(viewer, Permission.DOCUMENT_READ));
        check("viewer WRITE", hasPermission(viewer, Permission.DOCUMENT_WRITE));
        check("editor WRITE", hasPermission(editor, Permission.DOCUMENT_WRITE));
        check("editor DELETE", hasPermission(editor, Permission.DOCUMENT_DELETE));
        check("admin DELETE", hasPermission(admin, Permission.DOCUMENT_DELETE));

        System.out.println("\n=== Hybrid RBAC + Ownership Checks ===");
        check("editor EDIT own doc", canEditDocument(editor, editorDoc));
        check("editor EDIT admin doc", canEditDocument(editor, adminDoc));
        check("admin EDIT editor doc", canEditDocument(admin, editorDoc));
    }

    private static Set<Permission> resolvePermissions(User user) {
        return user.roles().stream()
                .flatMap(role -> ROLE_PERMISSIONS.getOrDefault(role, Set.of()).stream())
                .collect(Collectors.toSet());
    }

    private static boolean hasPermission(User user, Permission required) {
        return resolvePermissions(user).contains(required);
    }

    private static boolean canEditDocument(User user, Document doc) {
        if (user.roles().contains(Role.ADMIN)) {
            return true;
        }
        boolean isOwner = doc.ownerUsername().equals(user.username());
        return hasPermission(user, Permission.DOCUMENT_WRITE) && isOwner;
    }

    private static void check(String label, boolean allowed) {
        System.out.printf("%-28s -> %s%n", label, allowed ? "ALLOW (200)" : "DENY (403)");
    }
}
