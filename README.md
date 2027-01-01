# Peer Tutoring Exchange

Spring Boot **Lab 02 & Lab 03** backend for Scaler School of Technology (`edu.sst.peertutoringexchange`).

## Overview

**Peer Tutoring Exchange** is a REST API for a directory of peer tutors and the tutoring offers they publish. Each tutoring offer describes what a tutor will teach, the intended learner level, topic tags, and the tutor profile that owns it.

- **Lab 02 foundation**: Persisted `TutorProfile` and `TutoringOffer` modules with JPA relationships, DTO-based REST APIs, case-insensitive email uniqueness, and exact tag search.
- **Lab 03 extensions**: Jakarta Bean Validation (trimmed lengths, nested tag rules, parameter/ID checks), strict `PATCH` field-presence handling (rejecting explicit `null`, `{}` no-op, `[]` clears tags), database-level pagination (`Pageable` + `COUNT(DISTINCT ...)`), custom exceptions, standardized `ErrorResponse`, and centralized `GlobalExceptionHandler`.

Future final-project features (`TimeSlot`, `SessionRequest`, bookings, JWT/auth, roles, notifications, cancellations, session history, Docker/CI) remain intentionally outside this Lab 03 scope.

---

## Technologies & Prerequisites

- **Java 21** (tested with OpenJDK Temurin `21.0.11`)
- **Spring Boot 4.1.4** (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-boot-h2console`)
- **Hibernate ORM 7.4.18** via Spring Data JPA
- **H2 Database 2.4.240** (file-backed for local development, in-memory for tests)
- **PostgreSQL JDBC Driver** (optional `postgres` profile)
- **Jakarta Bean Validation**
- **JUnit 5 & Spring MockMvc**
- **Maven Wrapper** (`mvnw` / `mvnw.cmd`) — no global Maven installation required

---

## Project Structure

```text
Peer_Tutoring/
├── .mvn/wrapper/
├── src/
│   ├── main/
│   │   ├── java/edu/sst/peertutoringexchange/
│   │   │   ├── PeerTutoringExchangeApplication.java
│   │   │   ├── controller/
│   │   │   │   ├── TutorProfileController.java
│   │   │   │   └── TutoringOfferController.java
│   │   │   ├── dto/
│   │   │   │   ├── ErrorResponse.java
│   │   │   │   ├── TutorProfileCreateRequest.java
│   │   │   │   ├── TutorProfilePageResponse.java
│   │   │   │   ├── TutorProfilePatchRequest.java
│   │   │   │   ├── TutorProfileReplaceRequest.java
│   │   │   │   ├── TutorProfileResponse.java
│   │   │   │   ├── TutoringOfferCreateRequest.java
│   │   │   │   ├── TutoringOfferPageResponse.java
│   │   │   │   ├── TutoringOfferPatchRequest.java
│   │   │   │   ├── TutoringOfferReplaceRequest.java
│   │   │   │   └── TutoringOfferResponse.java
│   │   │   ├── entity/
│   │   │   │   ├── TutorProfile.java
│   │   │   │   └── TutoringOffer.java
│   │   │   ├── exception/
│   │   │   │   ├── DuplicateTutorProfileEmailException.java
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   ├── InvalidRequestException.java
│   │   │   │   ├── TutorProfileNotFoundException.java
│   │   │   │   └── TutoringOfferNotFoundException.java
│   │   │   ├── repository/
│   │   │   │   ├── TutorProfileRepository.java
│   │   │   │   └── TutoringOfferRepository.java
│   │   │   └── service/
│   │   │       ├── TutorProfileService.java
│   │   │       └── TutoringOfferService.java
│   │   └── resources/
│   │       ├── application.properties
│   │       └── application-postgres.properties
│   └── test/
│       ├── java/edu/sst/peertutoringexchange/
│       │   ├── Day1ValidationAndPatchIntegrationTests.java
│       │   ├── GlobalExceptionHandlerIntegrationTests.java
│       │   ├── PaginationIntegrationTests.java
│       │   ├── PeerTutoringExchangeApplicationTests.java
│       │   ├── TutorProfileIntegrationTests.java
│       │   └── TutoringOfferIntegrationTests.java
│       └── resources/
│           └── application-test.properties
├── PeerTutoringExchange.postman_collection.json
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

---

## Database Configuration

### Default Local Development (File-Backed H2)

Configured in `src/main/resources/application.properties`:

- URL: `jdbc:h2:file:./data/peer-tutoring-exchange;AUTO_SERVER=FALSE;WRITE_DELAY=0`
- Username: `sa` | Password: *(empty)*
- DDL strategy: `update` (`open-in-view=false`)
- `WRITE_DELAY=0` flushes committed writes immediately to disk so records survive restarts.
- `./data/` is git-ignored.
- H2 Web Console: `http://localhost:8080/h2-console`

### Automated Integration Tests (In-Memory H2)

Configured in `src/test/resources/application-test.properties` (`@ActiveProfiles("test")`):

- URL: `jdbc:h2:mem:peer_tutoring_exchange_test;DB_CLOSE_DELAY=-1`
- DDL strategy: `create-drop`
- Fully isolated from local `./data/` records.

### Optional PostgreSQL Profile

Configured in `src/main/resources/application-postgres.properties` with no committed credentials:

| Environment Variable | Default |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/peer_tutoring_exchange` |
| `DB_USERNAME` | *(empty)* |
| `DB_PASSWORD` | *(empty)* |
| `JPA_DDL_AUTO` | `update` |

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/peer_tutoring_exchange"
$env:DB_USERNAME="your_user"
$env:DB_PASSWORD="your_password"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=postgres"
```

---

## Setup, Run, Test & Build (Windows PowerShell)

```powershell
# Optional on Windows if the JVM needs explicit locale/timezone settings:
$env:MAVEN_OPTS="-Duser.language=en -Duser.country=US -Duser.timezone=UTC"
$env:JAVA_TOOL_OPTIONS="-Duser.language=en -Duser.country=US -Duser.timezone=UTC"

# Start the application (http://localhost:8080)
.\mvnw.cmd spring-boot:run

# Run all integration tests
.\mvnw.cmd test

# Package executable JAR
.\mvnw.cmd package -DskipTests
java -jar target\peer-tutoring-exchange-0.0.1-SNAPSHOT.jar
```

*(Note: If `.\mvnw.cmd clean test` hits a Windows directory lock inside `target/`, ensure no Java/IDE process holds the directory open, then retry or run `.\mvnw.cmd test`.)*

---

## API Endpoints

### Tutor Profiles (`/api/profiles`)

| Method | Path | Controller Method | Query / Path Validation | Success |
| --- | --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `@Valid` `TutorProfileCreateRequest` | `201 Created` (`TutorProfileResponse`) |
| `GET` | `/api/profiles` | `findAll` | `page` (default `0`, min `0`), `size` (default `10`, `1–100`) | `200 OK` (`TutorProfilePageResponse`) |
| `GET` | `/api/profiles/{id}` | `findById` | `@Positive id` | `200 OK` (`TutorProfileResponse`) |
| `PUT` | `/api/profiles/{id}` | `replace` | `@Positive id`, `@Valid` `TutorProfileReplaceRequest` | `200 OK` (`TutorProfileResponse`) |
| `PATCH` | `/api/profiles/{id}` | `patch` | `@Positive id`, `@Valid` `TutorProfilePatchRequest` | `200 OK` (`TutorProfileResponse`) |
| `GET` | `/api/profiles/search` | `searchByTag` | Required `tag` (trimmed, 1–40 chars), `page`, `size` | `200 OK` (`TutorProfilePageResponse`) |

### Tutoring Offers (`/api/listings`)

| Method | Path | Controller Method | Query / Path Validation | Success |
| --- | --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | `@Valid` `TutoringOfferCreateRequest` | `201 Created` (`TutoringOfferResponse`) |
| `GET` | `/api/listings` | `findAll` | `page` (default `0`, min `0`), `size` (default `10`, `1–100`) | `200 OK` (`TutoringOfferPageResponse`) |
| `GET` | `/api/listings/{id}` | `findById` | `@Positive id` | `200 OK` (`TutoringOfferResponse`) |
| `PUT` | `/api/listings/{id}` | `replace` | `@Positive id`, `@Valid` `TutoringOfferReplaceRequest` | `200 OK` (`TutoringOfferResponse`) |
| `PATCH` | `/api/listings/{id}` | `patch` | `@Positive id`, `@Valid` `TutoringOfferPatchRequest` | `200 OK` (`TutoringOfferResponse`) |
| `GET` | `/api/listings/search` | `searchByTag` | Required `tag` (trimmed, 1–40 chars), `page`, `size` | `200 OK` (`TutoringOfferPageResponse`) |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `@Positive ownerId`, `page`, `size` | `200 OK` (`TutoringOfferPageResponse`) |

*(An unknown syntactically valid `ownerId` returns `404 Not Found`; an existing owner with zero offers returns `200 OK` with an empty page.)*

### Example Requests

Create profile (`POST /api/profiles`):
```json
{
  "tutorName": "Asha Rao",
  "email": "asha@example.test",
  "bio": "Teaches Java to beginners",
  "tags": ["java"]
}
```

Create tutoring offer (`POST /api/listings`):
```json
{
  "title": "Java collections practice",
  "description": "Beginner exercises on lists and maps",
  "tags": ["collections"],
  "ownerId": 1
}
```

Search and paginate:
```http
GET /api/profiles/search?tag=JaVa&page=0&size=10
GET /api/listings/by-owner/1?page=0&size=5
```

---

## Validation Rules

Text fields and tag items are trimmed before validation (preserving `null` so missing vs explicit `null` checks remain accurate). Request DTOs store `tags` as `List<String>` so the 10-element limit is enforced **before** deduplication.

| Field | Create / Replace | Patch (when supplied) | Rule |
| --- | --- | --- | --- |
| `tutorName` / `title` | Required | Optional | Nonblank; **2–100** chars after trimming |
| `email` | Required | Optional | Nonblank; valid `@Email`; max **254** chars; unique case-insensitively |
| `bio` / `description` | Required | Optional | Nonblank; **5–1000** chars after trimming (multi-line supported) |
| `tags` | Required (`[]` allowed) | Optional (`[]` clears) | **0–10** elements; each nonblank, non-null, **1–40** chars after trimming |
| `ownerId` | Required | Optional | Positive integer (`@Positive`); must reference an existing `TutorProfile` |
| `{id}` / `{ownerId}` path vars | — | — | `@Positive` |
| `tag` search param | Required | — | Nonblank; **1–40** chars after trimming |
| `page` / `size` query params | Optional | — | `page >= 0` (default `0`); `1 <= size <= 100` (default `10`) |

---

## `PUT` vs `PATCH` Semantics

- **`PUT` (Full Replacement)**: Requires all editable fields. Preserves generated `id` and `createdAt`; updates `updatedAt`.
- **`PATCH` (Partial Update)**:
  - Tracks property presence via `@JsonIgnore` boolean flags set by Jackson during deserialization.
  - **Omitted fields**: Leave existing values untouched.
  - **Explicit `null` for required fields** (e.g., `{"email": null}` or `{"tags": null}`): Rejected with HTTP `400 Bad Request` and the **actual field name** in `ErrorResponse.errors` (before any database write).
  - **Empty object `{}`**: Valid no-op returning `200 OK` without changing `updatedAt`.
  - **Same-value update**: Leaves `updatedAt` unchanged.
  - **`{"tags": []}`**: Explicitly clears existing tags.

---

## Database-Level Pagination

All five collection endpoints paginate directly in the database using Spring Data `Pageable`, `PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"))`, and `Page<T>`. Tag searches use custom JPQL with `DISTINCT`, `LOWER(...)`, bound `:tag` parameters, and explicit `COUNT(DISTINCT ...)` count queries.

### Page Response Schema

`TutorProfilePageResponse` and `TutoringOfferPageResponse` expose exactly these seven JSON fields:

```json
{
  "content": [
    {
      "id": 1,
      "tutorName": "Asha Rao",
      "email": "asha@example.test",
      "bio": "Teaches Java to beginners",
      "tags": ["java"],
      "createdAt": "2026-12-25T22:22:34.569893",
      "updatedAt": "2026-12-25T22:22:34.569893"
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

- **No matching records** (`totalElements = 0`): `content: []`, `totalPages: 0`, `first: true`, `last: true`.
- **Out-of-range page with matching records** (e.g., `page = 999` with `totalElements = 12`, `size = 5`): `200 OK`, `content: []`, `page: 999`, `totalElements: 12`, `totalPages: 3`, `first: false`, `last: true`.

---

## Centralized Error Handling

All API errors are returned through `GlobalExceptionHandler` (`@RestControllerAdvice`) using the exact four-field `ErrorResponse` DTO (`status`, `message`, `path`, `errors` — never `null`, `{}` for non-field errors).

| Exception / Scenario | Handler Method | HTTP Status |
| --- | --- | --- |
| `TutorProfileNotFoundException` (missing profile or offer owner) | `handleTutorProfileNotFound` | `404 Not Found` |
| `TutoringOfferNotFoundException` (missing offer) | `handleTutoringOfferNotFound` | `404 Not Found` |
| `DuplicateTutorProfileEmailException` (case-insensitive, incl. DB `23505` on `tutor_profiles.email`) | `handleDuplicateTutorProfileEmail` | `409 Conflict` |
| `InvalidRequestException` (service-level validation) | `handleInvalidRequest` | `400 Bad Request` |
| `MethodArgumentNotValidException` (body validation) | `handleBodyValidation` | `400 Bad Request` |
| `ConstraintViolationException` / `HandlerMethodValidationException` (param & mixed body+path validation) | `handleParameterValidation` | `400 Bad Request` |
| Malformed JSON, wrong param type, missing required param/path var | `handleMalformedRequest` | `400 Bad Request` |
| `HttpRequestMethodNotSupportedException` | `handleMethodNotSupported` | `405 Method Not Allowed` |
| `HttpMediaTypeNotSupportedException` | `handleMediaTypeNotSupported` | `415 Unsupported Media Type` |
| `HttpMediaTypeNotAcceptableException` | `handleMediaTypeNotAcceptable` | `406 Not Acceptable` |
| `NoResourceFoundException` | `handleNoResourceFound` | `404 Not Found` |
| Unexpected `Exception` | `catchAll` | `500 Internal Server Error` |

In Spring Boot 4 / Spring MVC 7, methods with both `@Positive @PathVariable` and `@Valid @RequestBody` (`PUT`/`PATCH`) raise `HandlerMethodValidationException`. `handleParameterValidation` unwraps nested `ParameterErrors` and normalizes explicit-null `@AssertTrue` keys so `ErrorResponse.errors` contains clean field names (e.g., `"email"`, `"ownerId"`).

`TutorProfileService.saveWithEmailConflictTranslation` translates only SQLState `23505` violations referencing both `tutor_profiles` and `email` (no hardcoded generated H2 index names); unrelated constraint violations are rethrown. This exception-translation logic has been **verified against H2**; PostgreSQL exception formatting and constraint naming under the optional `postgres` profile have **not** been verified in this environment.

### Example Error Bodies

**`400 Bad Request` (validation / explicit-null PATCH):**
```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles/1",
  "errors": {
    "email": "Email must not be null"
  }
}
```

**`404 Not Found`:**
```json
{
  "status": 404,
  "message": "Tutor profile not found with id: 99999",
  "path": "/api/profiles/99999",
  "errors": {}
}
```

**`409 Conflict`:**
```json
{
  "status": 409,
  "message": "A tutor profile with email 'asha@example.test' already exists",
  "path": "/api/profiles",
  "errors": {}
}
```

**`500 Internal Server Error` (`catchAll` — details logged server-side only):**
```json
{
  "status": 500,
  "message": "Internal server error",
  "path": "/api/profiles",
  "errors": {}
}
```

---

## Postman Collection

Import `PeerTutoringExchange.postman_collection.json` from the project root. It uses `{{baseUrl}}` (default `http://localhost:8080`), automatically captures `{{profileId}}` and `{{offerId}}`, and contains **36 requests** across 5 folders:

1. **Tutor Profiles** (7 requests) — create, paginated list, get by ID, `PUT`, `PATCH`, mixed-case tag search, no-match search
2. **Tutoring Offers** (7 requests) — create, paginated list, get by ID, `PUT`, `PATCH`, mixed-case tag search, by-owner lookup
3. **Pagination** (7 requests) — defaults, custom page/size, `size=1`, `size=100`, out-of-range `page=999`, `size=101` (`400`), `page=-1` (`400`)
4. **Validation Errors** (7 requests) — invalid email, overlong fields, blank offer fields, 11 tags, `ownerId=0`, explicit-null `PATCH`, empty `{}` no-op `PATCH`
5. **Resource and Framework Errors** (8 requests) — missing profile (`404`), missing offer (`404`), unknown owner (`404`), duplicate email (`409`), malformed JSON (`400`), `405`, `415`, `406`

> **Database safety warning:** Sample Postman requests create persistent records. **Do not delete or modify your existing `./data/` database.** To run the collection safely, start the app against a separate disposable H2 database location (for example `./data-postman/`):
>
> ```powershell
> .\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.datasource.url=jdbc:h2:file:./data-postman/peer-tutoring-exchange;AUTO_SERVER=FALSE;WRITE_DELAY=0"
> ```
>
> When finished, stop the app and remove only the disposable `./data-postman/` directory.

---

## Verification Results (Day 4 — `.\mvnw.cmd test`, Java 21)

| Test Class | Run | Failures | Errors | Skipped |
| --- | ---: | ---: | ---: | ---: |
| `Day1ValidationAndPatchIntegrationTests` | 8 | 0 | 0 | 0 |
| `GlobalExceptionHandlerIntegrationTests` | 7 | 0 | 0 | 0 |
| `PaginationIntegrationTests` | 7 | 0 | 0 | 0 |
| `PeerTutoringExchangeApplicationTests` | 1 | 0 | 0 | 0 |
| `TutoringOfferIntegrationTests` | 5 | 0 | 0 | 0 |
| `TutorProfileIntegrationTests` | 6 | 0 | 0 | 0 |
| **Total** | **34** | **0** | **0** | **0** |

Result: **BUILD SUCCESS** (`34 run, 0 failures, 0 errors, 0 skipped`, total time `20.189 s`, isolated in-memory H2 `test` profile).
