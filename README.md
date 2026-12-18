# Java Backend Workbench

A hands-on learning repository for **Java 21**, **Spring Boot**, and **Role-Based Access Control (RBAC)** with JWT authentication, Spring Security, JPA/H2, and automated integration tests.

## What's Inside

```text
java-backend-workbench/
├── docs/                                # Step-by-step learning guides
│   ├── 01-java-essentials.md            # Modern Java features used in Spring Boot
│   ├── 02-spring-boot-basics.md         # DI, REST controllers, JPA, DTOs, errors
│   ├── 03-rbac-and-spring-security.md   # Roles vs permissions, JWT filter chain, @PreAuthorize
│   └── 04-exercises-and-challenges.md   # Practice tasks to reinforce what you learn
└── examples/
    ├── 01-java-basics/                  # Pure Java examples (no Spring required)
    │   ├── JavaFeaturesDemo.java        # Records, Optional, Streams, sealed types
    │   └── RbacBasicsDemo.java          # Pure Java RBAC permission evaluator
    └── 02-springboot-rbac-api/          # Full Spring Boot 3.5 + Security 6.5 + JWT RBAC API
        ├── pom.xml
        ├── requests.http                # Ready-to-run HTTP requests
        ├── src/main/java/...            # Auth, RBAC entities, security filter, controllers
        └── src/test/java/...            # Unit & MockMvc integration tests
```

## Recommended Learning Path

1. Read [docs/01-java-essentials.md](docs/01-java-essentials.md) and run `examples/01-java-basics/`.
2. Read [docs/02-spring-boot-basics.md](docs/02-spring-boot-basics.md) to learn how Spring Boot structures an API.
3. Read [docs/03-rbac-and-spring-security.md](docs/03-rbac-and-spring-security.md) while browsing `examples/02-springboot-rbac-api/`.
4. Run the Spring Boot API, test endpoints with `requests.http` or `curl`, and inspect the tests in `src/test/`.
5. Complete the challenges in [docs/04-exercises-and-challenges.md](docs/04-exercises-and-challenges.md).

## Prerequisites

The Spring Boot example targets **Java 21 LTS** and **Maven 3.9+**.

On macOS with Homebrew:

```bash
brew install openjdk@21 maven
```

Then make Java 21 available in your shell (for Apple Silicon Macs):

```bash
sudo ln -sfn /opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk /Library/Java/JavaVirtualMachines/openjdk-21.jdk
export PATH="/opt/homebrew/opt/openjdk@21/bin:$PATH"
java -version
mvn -version
```

> **Alternative:** Use [SDKMAN!](https://sdkman.io/) to manage JDK and Maven versions cleanly:
> `sdk install java 21-tem && sdk install maven`

## Quick Start

### 1. Run Pure Java Examples

```bash
cd examples/01-java-basics
javac *.java
java JavaFeaturesDemo
java RbacBasicsDemo
```

### 2. Run the Spring Boot RBAC API

```bash
cd examples/02-springboot-rbac-api
mvn test                 # Run unit & RBAC integration tests
mvn spring-boot:run      # Start API on http://localhost:8080
```

> **Note:** The app uses an in-memory **H2** database, so no Docker or PostgreSQL setup is required. Data resets on every restart and is automatically seeded by `DataSeeder`.
> While running locally, you can inspect tables at `http://localhost:8080/h2-console` using JDBC URL `jdbc:h2:mem:rbacdb`, username `sa`, and an empty password.

## Seeded Demo Accounts

| Username | Password | Role | Permissions |
| --- | --- | --- | --- |
| `admin` | `Admin123!` | `ADMIN` | `DOCUMENT_READ`, `DOCUMENT_WRITE`, `DOCUMENT_DELETE`, `USER_READ`, `USER_MANAGE` |
| `editor` | `Editor123!` | `EDITOR` | `DOCUMENT_READ`, `DOCUMENT_WRITE` |
| `viewer` | `Viewer123!` | `VIEWER` | `DOCUMENT_READ` |

## API Endpoint & Access Matrix

| Method | Endpoint | Access Rule | Notes |
| --- | --- | --- | --- |
| `GET` | `/api/public/health` | Public | Health check |
| `POST` | `/api/auth/register` | Public | Always assigns `VIEWER` role |
| `POST` | `/api/auth/login` | Public | Returns JWT + roles/permissions |
| `GET` | `/api/auth/me` | Authenticated | Current user profile |
| `GET` | `/api/documents` | `DOCUMENT_READ` | Viewers see published docs only; editors/admins see all |
| `GET` | `/api/documents/{id}` | `DOCUMENT_READ` | Drafts visible only to owner or editor/admin |
| `POST` | `/api/documents` | `DOCUMENT_WRITE` | Current user becomes document owner |
| `PUT` | `/api/documents/{id}` | `ADMIN` **or** (`DOCUMENT_WRITE` **and** owner) | Hybrid RBAC + ownership check |
| `DELETE` | `/api/documents/{id}` | `DOCUMENT_DELETE` | Admin only by default |
| `GET` | `/api/admin/users` | `ROLE_ADMIN` | Lists all users & roles |
| `PUT` | `/api/admin/users/{id}/roles` | `USER_MANAGE` | Replaces a user's roles |
| `GET` | `/api/admin/roles` | `ROLE_ADMIN` | Lists roles & their permissions |

## Tech Stack Note

- **Spring Boot `3.5.16`** (Java 21 LTS, Spring Security 6.5, Jackson 2) is used here because it is well-documented and matches the vast majority of ecosystem guides and libraries (including `jjwt 0.13.0`).
- Spring Boot 4.x / Spring Security 7 notes (modular starters like `spring-boot-starter-webmvc`, Jackson 3, etc.) are included in [docs/03-rbac-and-spring-security.md](docs/03-rbac-and-spring-security.md) so you're ready when upgrading.
