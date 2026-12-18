# 04 — Hands-On Exercises & Challenges

Once you can run `mvn test` and explore the endpoints in `examples/02-springboot-rbac-api/`, work through these exercises in order. Each one teaches a real backend skill.

## Exercise 1: Add a `MODERATOR` Role (Easy)

**Goal:** Prove the power of permission-based RBAC.

1. Add `DOCUMENT_PUBLISH` permission in `DataSeeder`.
2. Add a `MODERATOR` role with `DOCUMENT_READ`, `DOCUMENT_WRITE`, `DOCUMENT_PUBLISH`, and `DOCUMENT_DELETE`.
3. Seed a user `moderator` / `Moderator123!` with role `MODERATOR`.
4. Add a `POST /api/documents/{id}/publish` endpoint secured with `@PreAuthorize("hasAuthority('DOCUMENT_PUBLISH')")`.
5. Grant `DOCUMENT_PUBLISH` to `ADMIN` as well.
6. Write an integration test verifying:
   - `viewer` gets `403`
   - `editor` gets `403`
   - `moderator` gets `200`

## Exercise 2: Allow Admins to Disable/Enable Users (Easy–Medium)

1. Add `PATCH /api/admin/users/{id}/status` taking `record UpdateUserStatusRequest(boolean enabled) {}`.
2. Protect it with `@PreAuthorize("hasAuthority('USER_MANAGE')")`.
3. Prevent an admin from disabling their own account (throw `BadRequestException` or `ConflictException` → `400`/`409`).
4. Verify in a test that a disabled user's **existing** JWT stops working (`401` on next request).

## Exercise 3: Pagination & Filtering on `/api/documents` (Medium)

1. Accept `Pageable` (`?page=0&size=10&sort=createdAt,desc`) and optional `?search=...`.
2. Update `DocumentRepository` to return `Page<Document>`.
3. Return a clean `PageResponse<DocumentResponse>` record instead of leaking Spring's raw `PageImpl` JSON structure.

## Exercise 4: Refresh Tokens & Logout (Medium–Hard)

Access tokens should be short-lived (e.g., 15 minutes).
1. Create a `RefreshToken` entity (`tokenHash`, `user`, `expiresAt`, `revoked`).
2. Return both `accessToken` and `refreshToken` from `/api/auth/login`.
3. Add `POST /api/auth/refresh` (rotate the refresh token on every use!).
4. Add `POST /api/auth/logout` (revoke the refresh token).
5. Store only a **hash** of the refresh token in the DB (just like passwords!).

## Exercise 5: Audit Logging for Sensitive Actions (Hard)

1. Create an `AuditLog` entity (`actor`, `action`, `targetType`, `targetId`, `timestamp`, `details`).
2. Record entries whenever:
   - A user's roles change
   - A document is deleted
   - Login fails
3. Expose `GET /api/admin/audit-logs` guarded by a new `AUDIT_READ` permission.

## Exercise 6: Switch from H2 to PostgreSQL + Flyway (Hard)

1. Add `postgresql` and `flyway-core` dependencies in `pom.xml`.
2. Create `src/main/resources/application-postgres.yml` (keep H2 as the default test profile!).
3. Write `V1__init_schema.sql` under `src/main/resources/db/migration/`.
4. Set `spring.jpa.hibernate.ddl-auto: validate`.
5. Run the app against a local or Docker PostgreSQL instance with `--spring.profiles.active=postgres`.
