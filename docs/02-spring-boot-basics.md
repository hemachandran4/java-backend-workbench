# 02 — Spring Boot Basics

Spring Boot lets you build production-ready Java web services with minimal configuration. This guide explains the building blocks used in `examples/02-springboot-rbac-api/`.

## 1. Inversion of Control (IoC) & Dependency Injection (DI)

Instead of creating dependencies with `new`, Spring creates and manages objects (called **beans**) inside its **ApplicationContext**, and injects them where needed.

Always prefer **constructor injection**:

```java
@Service
public class DocumentService {
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;

    public DocumentService(DocumentRepository documentRepository, UserRepository userRepository) {
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
    }
}
```

Why constructor injection?
- Dependencies are `final` and guaranteed non-null.
- Easy to instantiate in plain unit tests without starting Spring.
- Avoids circular dependencies quietly hiding until runtime.

Common stereotype annotations:
- `@RestController` — handles HTTP requests and serializes return values to JSON
- `@Service` — business logic layer
- `@Repository` — data access (Spring Data interfaces don't strictly need it, it's automatic)
- `@Component` — general Spring-managed bean (e.g., `JwtAuthenticationFilter`, `DocumentSecurity`)
- `@Configuration` — declares `@Bean` factory methods

## 2. Layered Architecture

A typical Spring Boot REST API follows a clean flow:

```mermaid
flowchart LR
    Client["HTTP Client"] --> Filter["Security Filter Chain"]
    Filter --> Controller["@RestController (HTTP / DTOs / Validation)"]
    Controller --> Service["@Service (Business Rules / Transactions)"]
    Service --> Repo["JpaRepository (SQL via Hibernate)"]
    Repo --> DB[("H2 / PostgreSQL")]
```

| Layer | Responsibility | Should NOT do |
| --- | --- | --- |
| **Controller** | Parse requests, validate DTOs, return status codes | Write SQL or complex business logic |
| **Service** | Enforce domain rules, map entities ↔ DTOs, manage `@Transactional` | Deal with raw `HttpServletRequest` |
| **Repository** | Query/save entities | Format HTTP error messages |
| **Entity** | Map Java objects to DB tables | Be returned directly as API responses |

## 3. Why DTOs Matter (Never Expose Entities Directly)

Returning JPA `@Entity` objects directly from a controller causes real bugs:
1. **Security leaks:** accidentally returning `passwordHash` in JSON!
2. **Infinite recursion:** bidirectional relations (`User` → `roles` → `users`) crash JSON serialization.
3. **API coupling:** renaming a DB column breaks frontend clients.

That's why our API uses dedicated Java `record` DTOs under `dto/` (e.g., `UserResponse`, `DocumentResponse`, `CreateDocumentRequest`).

## 4. Bean Validation

Add annotations to request records and put `@Valid` on the controller parameter:

```java
public record CreateDocumentRequest(
    @NotBlank @Size(max = 120) String title,
    @NotBlank String content,
    boolean published
) {}

@PostMapping
public ResponseEntity<DocumentResponse> create(@Valid @RequestBody CreateDocumentRequest request) { ... }
```

When validation fails, Spring throws `MethodArgumentNotValidException`, which our `GlobalExceptionHandler` turns into a `400 Bad Request` with field-level error messages.

## 5. Spring Data JPA Basics

Extending `JpaRepository<Entity, IdType>` gives you `findById`, `findAll`, `save`, `deleteById`, pagination, and derived query methods automatically:

```java
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
```

### Important JPA Gotchas
- Avoid SQL reserved words as table names (`users`, `roles`, `permissions`, `documents` instead of `user`, `role`, etc.).
- Understand `FetchType.EAGER` vs `FetchType.LAZY`:
  - `Role` and `Permission` sets on `User` are small and needed on almost every authenticated request, so loading them cleanly matters.
  - `@Transactional(readOnly = true)` keeps Hibernate sessions open during service reads and improves read performance.
- In real production apps, set `spring.jpa.hibernate.ddl-auto: validate` and manage schema changes with **Flyway** or **Liquibase** (for this learning repo we use `create-drop` with H2 so it resets cleanly every run).

## 6. Central Error Handling (`@RestControllerAdvice`)

`GlobalExceptionHandler` catches exceptions across all controllers and returns a consistent JSON payload:

```json
{
  "timestamp": "2026-12-18T16:00:00Z",
  "status": 403,
  "error": "Forbidden",
  "message": "Access is denied",
  "path": "/api/documents/1",
  "fieldErrors": {}
}
```

Note: exceptions thrown inside **Spring Security filters** (before reaching a controller) aren't caught by `@RestControllerAdvice` — that's why `SecurityConfig` also configures a custom `AuthenticationEntryPoint` (401) and `AccessDeniedHandler` (403)!

## 7. Configuration with `application.yml`

Spring Boot binds YAML keys to `@ConfigurationProperties` records/classes (see `JwtProperties.java`). Always keep secrets configurable via environment variables:

```yaml
app:
  jwt:
    secret: ${JWT_SECRET:dev-only-fallback}
    expiration-minutes: 60
```

## Next Step

Read [03-rbac-and-spring-security.md](03-rbac-and-spring-security.md) to trace every request through authentication, JWT validation, and RBAC checks.
