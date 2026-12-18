# Example 02 — Spring Boot RBAC API

A complete, minimal REST API demonstrating **Java 21**, **Spring Boot 3.5.16**, **Spring Security 6.5**, **JWT (`jjwt 0.13.0`)**, **Spring Data JPA (H2)**, and **Role-Based Access Control (Users ↔ Roles ↔ Permissions)** with ownership checks.

## Run

Requires **Java 21** and **Maven 3.9+** (see root [README.md](../../README.md) for install instructions):

```bash
mvn test               # Run JWT unit tests & RBAC integration tests
mvn spring-boot:run    # Start on http://localhost:8080
```

Then try the pre-written requests in [requests.http](requests.http) (works in VS Code REST Client and IntelliJ HTTP Client) or inspect the H2 database at `http://localhost:8080/h2-console` (`jdbc:h2:mem:rbacdb`, user `sa`, empty password).

## Suggested Code Reading Order

1. `domain/` — `Permission`, `Role`, `User`, `Document` (the RBAC data model)
2. `config/DataSeeder.java` — seeded permissions, roles, demo users, and sample docs
3. `security/CustomUserDetailsService.java` — how roles (`ROLE_*`) and permissions become Spring `GrantedAuthority` objects
4. `security/JwtService.java` & `security/JwtAuthenticationFilter.java` — stateless JWT flow
5. `config/SecurityConfig.java` — `SecurityFilterChain`, URL-level rules, `@EnableMethodSecurity`
6. `security/DocumentSecurity.java` — SpEL helper for ownership checks
7. `controller/DocumentController.java` & `controller/AdminController.java` — `@PreAuthorize` in action
8. `src/test/java/com/workbench/rbac/RbacIntegrationTest.java` — end-to-end verification of every access rule
