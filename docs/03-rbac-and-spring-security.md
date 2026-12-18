# 03 — RBAC & Spring Security (Deep Dive)

This guide explains **Role-Based Access Control (RBAC)** and how it maps directly onto Spring Security 6.5 and the code in `examples/02-springboot-rbac-api/`.

## 1. Authentication vs Authorization

- **Authentication (AuthN):** *Who are you?* (e.g., verify username + BCrypt password, or validate a signed JWT). Failure → `401 Unauthorized`.
- **Authorization (AuthZ):** *What are you allowed to do?* (e.g., does this user have `ROLE_ADMIN` or `DOCUMENT_DELETE`?). Failure → `403 Forbidden`.

## 2. The RBAC Data Model: Users ↔ Roles ↔ Permissions

A common beginner mistake is hardcoding `if (user.role == "ADMIN")` everywhere. Instead, separate **roles** (who the user is in the organization) from **permissions** (fine-grained capabilities):

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned_to
    ROLES ||--o{ ROLE_PERMISSIONS : grants
    PERMISSIONS ||--o{ ROLE_PERMISSIONS : granted_by
    USERS ||--o{ DOCUMENTS : owns
```

Why this pays off:
- Your endpoints check **permissions** like `hasAuthority('DOCUMENT_DELETE')` instead of brittle role lists.
- If tomorrow you add a `MODERATOR` role that can also delete documents, you just map `MODERATOR -> DOCUMENT_DELETE` in the DB—**no controller code changes needed**.

### Spring Security's `ROLE_` Prefix Convention

Spring Security represents **both** roles and permissions as `GrantedAuthority` strings:
- `hasRole("ADMIN")` checks for authority `"ROLE_ADMIN"` (Spring adds `ROLE_` automatically).
- `hasAuthority("DOCUMENT_DELETE")` checks for the **exact** string `"DOCUMENT_DELETE"`.

Look at `CustomUserDetailsService.java` to see how we emit **both** into the user's `GrantedAuthority` collection:
- Each role `ADMIN` → `SimpleGrantedAuthority("ROLE_ADMIN")`
- Each permission `DOCUMENT_DELETE` → `SimpleGrantedAuthority("DOCUMENT_DELETE")`

## 3. Stateless JWT Request Lifecycle

Our API uses `SessionCreationPolicy.STATELESS`, meaning the server stores **no HTTP sessions**. Every protected request carries `Authorization: Bearer <token>`:

```mermaid
sequenceDiagram
    participant C as Client
    participant F as JwtAuthenticationFilter
    participant J as JwtService
    participant U as CustomUserDetailsService
    participant S as SecurityContextHolder
    participant A as Controller (@PreAuthorize)

    C->>F: GET /api/documents (Authorization: Bearer <jwt>)
    F->>J: validate & extract username from JWT
    J-->>F: username (valid signature & not expired)
    F->>U: loadUserByUsername(username)
    U-->>F: UserDetails (ROLE_* + permissions)
    F->>S: store UsernamePasswordAuthenticationToken
    F->>A: continue FilterChain
    A->>S: evaluate @PreAuthorize against authorities
    A-->>C: 200 OK (or 403 Forbidden)
```

> **Why reload `UserDetails` from DB in `JwtAuthenticationFilter`?**
> In a learning/small app, reloading from the DB guarantees that if an admin revokes a user's role or disables their account, the change takes effect **immediately** on the next request instead of waiting for the JWT to expire. At very high scale, you might cache `UserDetails` or use short-lived access tokens (5–15 min) + refresh tokens.

## 4. Three Layers of Authorization in This Repo

### Layer 1: URL-Level Rules (`SecurityConfig`)
Good for broad coarse-grained boundaries:

```java
.authorizeHttpRequests(auth -> auth
    .requestMatchers("/api/public/**", "/api/auth/register", "/api/auth/login").permitAll()
    .requestMatchers("/api/admin/**").hasRole("ADMIN")
    .anyRequest().authenticated()
)
```

### Layer 2: Method-Level Rules (`@PreAuthorize`)
Enabled via `@EnableMethodSecurity` on `SecurityConfig`. Best for fine-grained permission checks right on the method:

```java
@DeleteMapping("/{id}")
@PreAuthorize("hasAuthority('DOCUMENT_DELETE')")
public ResponseEntity<Void> delete(@PathVariable Long id) { ... }
```

### Layer 3: Hybrid RBAC + Ownership (ABAC-lite)
Sometimes a role/permission isn't enough—e.g., an `EDITOR` should edit **their own** documents, while an `ADMIN` can edit **any** document:

```java
@PutMapping("/{id}")
@PreAuthorize("hasRole('ADMIN') or (hasAuthority('DOCUMENT_WRITE') and @documentSecurity.isOwner(#id, authentication.name))")
public DocumentResponse update(@PathVariable Long id, @Valid @RequestBody UpdateDocumentRequest request) { ... }
```

Here `@documentSecurity` calls a Spring bean (`DocumentSecurity.java`) right from Spring Expression Language (SpEL)!

## 5. Common RBAC & Security Pitfalls

1. **Self-assigning roles during registration:** Never accept a `roles` field on `POST /api/auth/register`. Always assign the least-privileged default role (`VIEWER`) on the server.
2. **Storing plaintext passwords:** Always hash with `BCryptPasswordEncoder` (never MD5/SHA-256).
3. **Weak or hardcoded JWT secrets:** HS256 requires at least 256 bits (32 bytes). Load secrets from env vars or a secrets manager in production.
4. **Forgetting `@EnableMethodSecurity`:** Without it, `@PreAuthorize` annotations are silently ignored!
5. **Confusing `hasRole('ROLE_ADMIN')`:** Don't double-prefix! Write `hasRole('ADMIN')` (Spring adds `ROLE_`), or `hasAuthority('ROLE_ADMIN')`.
6. **Leaking unpublished/other users' data in list queries:** Endpoint access isn't enough—filter query results in the service layer (see `DocumentService.listVisibleDocuments`).
7. **Spring's `@PreAuthorize` with self-invocation:** Calling `this.otherMethod()` inside the same bean bypasses the Spring AOP proxy, so `@PreAuthorize` won't fire! Always put it on the public entry-point method called by another bean (like the controller).

## 6. Note on Spring Boot 4.x / Spring Security 7

This repo uses **Spring Boot 3.5.16** + **Spring Security 6.5** because it is widely documented and pairs cleanly with `jjwt 0.13.0` and Jackson 2. When you move to Spring Boot 4.x / Spring Security 7, expect:
- Modular starters: `spring-boot-starter-web` → `spring-boot-starter-webmvc`, and `spring-boot-starter-security-test` for security test annotations.
- **Jackson 3** (`tools.jackson.*`) instead of Jackson 2 (`com.fasterxml.jackson.*`).
- Removed deprecated APIs (this repo already avoids deprecated APIs like `WebSecurityConfigurerAdapter`, `DaoAuthenticationProvider()`, and `parserBuilder()`!).
