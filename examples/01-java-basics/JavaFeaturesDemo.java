import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Highlights modern Java features you will use constantly in Spring Boot APIs:
 * records, Optional, Streams, immutability, and pattern matching instanceof.
 */
public class JavaFeaturesDemo {

    // 1. Record: immutable data carrier (perfect for DTOs in Spring Boot!)
    record UserDto(Long id, String username, boolean active, List<String> roles) {
        // Compact constructor for validation
        UserDto {
            if (username == null || username.isBlank()) {
                throw new IllegalArgumentException("username cannot be blank");
            }
            roles = List.copyOf(roles); // defensive copy
        }
    }

    public static void main(String[] args) {
        List<UserDto> users = List.of(
                new UserDto(1L, "admin", true, List.of("ADMIN")),
                new UserDto(2L, "editor", true, List.of("EDITOR")),
                new UserDto(3L, "inactive_user", false, List.of("VIEWER")),
                new UserDto(4L, "viewer", true, List.of("VIEWER"))
        );

        // 2. Streams + method references (equivalent to map/filter pipelines)
        List<String> activeUsernames = users.stream()
                .filter(UserDto::active)
                .map(UserDto::username)
                .sorted()
                .toList();
        System.out.println("Active users: " + activeUsernames);

        // 3. Optional: explicit handling instead of returning null
        Optional<UserDto> maybeEditor = findByUsername(users, "editor");
        maybeEditor.ifPresentOrElse(
                user -> System.out.println("Found: " + user.username() + " with roles " + user.roles()),
                () -> System.out.println("User not found")
        );

        // 4. Pattern matching for instanceof
        Object payload = Map.of("role", "EDITOR");
        if (payload instanceof Map<?, ?> map) {
            System.out.println("Payload role = " + map.get("role"));
        }
    }

    private static Optional<UserDto> findByUsername(List<UserDto> users, String username) {
        return users.stream()
                .filter(user -> user.username().equals(username))
                .findFirst();
    }
}
