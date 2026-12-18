# 01 — Modern Java Essentials for Spring Boot

If you already know another language (Python, JavaScript/TypeScript, Go, etc.), this guide highlights the **exact Java 21 features** you will see over and over in Spring Boot backend code.

## 1. Classes, Records, and Immutability

Backend APIs pass lots of data around as **DTOs** (Data Transfer Objects). In modern Java, use a `record` for immutable data carriers instead of writing boilerplate getters, `equals`, `hashCode`, and `toString`:

```java
public record LoginRequest(String username, String password) {}
```

You automatically get:
- `request.username()` and `request.password()`
- Value-based `equals()` and `hashCode()`
- Clean `toString()`
- Full compatibility with Jackson JSON serialization and Jakarta Bean Validation annotations (`@NotBlank`, `@Email`, etc.)

Use regular classes when:
- You need mutable state (like JPA `@Entity` classes)
- You need inheritance or lifecycle hooks

## 2. Interfaces & Dependency Inversion

In Spring Boot, you often depend on an interface rather than a concrete class:

```java
public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByPublishedTrue();
}
```

Spring Data generates the implementation at runtime! Knowing how interfaces work explains half of Spring's "magic."

## 3. Enums for Finite Concepts

Roles and permissions are great fits for `enum` types in Java (prevents typo bugs like `"ADMN"`):

```java
public enum RoleName {
    VIEWER,
    EDITOR,
    ADMIN
}
```

You can also store role/permission names in the database so they can be assigned dynamically without redeploying—and you'll see both patterns in this repo!

## 4. `Optional<T>` Instead of Returning `null`

Repositories return `Optional<User>` to force callers to explicitly handle the "not found" case:

```java
User user = userRepository.findByUsername(username)
    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
```

Avoid calling `.get()` blindly—prefer `.orElseThrow(...)`, `.map(...)`, or `.orElse(...)`.

## 5. Streams & Lambdas

You will constantly transform entities into DTOs or extract roles/permissions using streams:

```java
List<String> permissions = user.getRoles().stream()
    .flatMap(role -> role.getPermissions().stream())
    .map(Permission::getName)
    .distinct()
    .sorted()
    .toList();
```

Notice `Permission::getName` is a **method reference**, shorthand for `permission -> permission.getName()`.

## 6. Collections Cheat Sheet

| Type | Ordered? | Duplicates? | Typical Use in Backend Code |
| --- | --- | --- | --- |
| `List<T>` | Yes | Yes | Ordered API responses, query results |
| `Set<T>` | Usually no (`HashSet`) | No | Roles, permissions, JPA `@ManyToMany` associations |
| `Map<K, V>` | No (`HashMap`) | Unique keys | Lookup tables, JSON-like key/value metadata |

## 7. Exceptions & Error Handling

Java has:
- **Checked exceptions** (must be declared or caught, e.g., `IOException`)
- **Unchecked exceptions** (subclasses of `RuntimeException`, e.g., `IllegalArgumentException`)

Spring Boot REST APIs almost always use **custom unchecked exceptions** (like `ResourceNotFoundException` or `ConflictException`) caught centrally by `@RestControllerAdvice` and converted into clean HTTP JSON responses.

## 8. Annotations

Annotations (`@RestController`, `@Service`, `@Entity`, `@PreAuthorize`) are metadata read by Spring at startup or runtime via reflection/proxies. They don't do anything by themselves—the framework interprets them.

## Try It Next

Run the standalone examples in `examples/01-java-basics/`:
- `JavaFeaturesDemo.java` — records, Optional, streams, sealed interfaces, pattern matching
- `RbacBasicsDemo.java` — a tiny RBAC engine in pure Java with no framework
