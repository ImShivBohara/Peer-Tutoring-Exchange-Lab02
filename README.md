# Peer Tutoring Exchange

Spring Boot **Lab 02** assignment for Scaler School of Technology (`edu.sst.peertutoringexchange`).

## Overview

**Peer Tutoring Exchange** is a REST API for a directory of peer tutors and the tutoring offers they publish. Each tutoring offer describes what a tutor will teach, the intended learner level, topic tags, and the tutor profile that owns it.

### Broader Product Vision (Future Labs)

As outlined in `Peer Tutoring.pdf`, the long-term product vision expands this backend into a full scheduling and booking platform with:

- User accounts, JWT authentication, and role-based permissions
- Published tutoring time slots (`TimeSlot`) with non-overlap rules
- Learner session requests (`SessionRequest`) and tutor accept/decline decisions
- In-app notifications
- Booking status transitions (`Pending` → `Confirmed` / `Declined` / `Cancelled`, `Confirmed` → `Cancelled` / `Completed`)
- Session history and cancellation workflows
- Transactional protection against double booking and concurrent overlapping confirmations
- File uploads, pagination, Docker packaging, and CI testing

### Included in Lab 02 (Authoritative Scope)

Following `lab-02-peer-tutoring-exchange.pdf`, **only** the two core persisted modules and their DTO-based REST APIs are implemented in this submission:

1. **`TutorProfile`** (`/api/profiles`) — create, list, retrieve by ID, full replace (`PUT`), partial update (`PATCH`), and case-insensitive exact tag search.
2. **`TutoringOffer`** (`/api/listings`) — create, list, retrieve by ID, full replace (`PUT`), partial update (`PATCH`), case-insensitive exact tag search, and lookup by owning tutor profile ID.

### Intentionally Postponed

To keep Lab 02 focused on the grading rubric, the following are **not** implemented yet:

- `TimeSlot`, `SessionRequest`, and booking/reservation workflows
- Authentication, JWT, user accounts, and roles
- Notifications, cancellations, and session history
- Pagination
- Global `@ControllerAdvice` exception handler (uses Spring's `ResponseStatusException` + default error JSON)
- Concurrent booking conflict protection
- Docker packaging and CI workflows

---

## Technologies Used

- **Java 21** (tested with OpenJDK 21.0.11)
- **Spring Boot 4.1.4** (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-boot-h2console`)
- **Hibernate ORM 7.4.18** via Spring Data JPA
- **H2 Database 2.4.240** (file-backed for local development, in-memory for tests)
- **PostgreSQL JDBC Driver** (optional `postgres` profile)
- **Bean Validation** (Jakarta Validation)
- **JUnit 5 & Spring MockMvc** (`spring-boot-starter-webmvc-test`, `spring-boot-starter-data-jpa-test`, `spring-boot-starter-validation-test`)
- **Maven Wrapper** (`mvnw` / `mvnw.cmd`)

---

## Project Directory Structure

```text
LAB 02/
├── .mvn/wrapper/
├── src/
│   ├── main/
│   │   ├── java/edu/sst/peertutoringexchange/
│   │   │   ├── PeerTutoringExchangeApplication.java
│   │   │   ├── controller/
│   │   │   │   ├── TutorProfileController.java
│   │   │   │   └── TutoringOfferController.java
│   │   │   ├── dto/
│   │   │   │   ├── TutorProfileCreateRequest.java
│   │   │   │   ├── TutorProfilePatchRequest.java
│   │   │   │   ├── TutorProfileReplaceRequest.java
│   │   │   │   ├── TutorProfileResponse.java
│   │   │   │   ├── TutoringOfferCreateRequest.java
│   │   │   │   ├── TutoringOfferPatchRequest.java
│   │   │   │   ├── TutoringOfferReplaceRequest.java
│   │   │   │   └── TutoringOfferResponse.java
│   │   │   ├── entity/
│   │   │   │   ├── TutorProfile.java
│   │   │   │   └── TutoringOffer.java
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

## Prerequisites & Setup

- **JDK 21** (`java -version`)
- Internet access on the first run so Maven Wrapper can download dependencies (no global Maven installation required)
- PostgreSQL is **not** required for default local development or testing

### Database Configuration

#### Default (Local File-Backed H2)

Configured in `src/main/resources/application.properties`:

- JDBC URL: `jdbc:h2:file:./data/peer-tutoring-exchange;AUTO_SERVER=FALSE;WRITE_DELAY=0`
- Username: `sa`
- Password: *(empty)*
- DDL strategy: `spring.jpa.hibernate.ddl-auto=update`
- `WRITE_DELAY=0` flushes committed writes immediately to disk so records survive application restarts (even abrupt stops).
- The `./data/` directory is listed in `.gitignore`.
- H2 Web Console is enabled at `http://localhost:8080/h2-console`.

#### Integration Tests (In-Memory H2)

Configured in `src/test/resources/application-test.properties` and activated with `@ActiveProfiles("test")`:

- JDBC URL: `jdbc:h2:mem:peer_tutoring_exchange_test;DB_CLOSE_DELAY=-1`
- DDL strategy: `create-drop`
- Keeps automated tests isolated from local `./data/` records.

#### Optional PostgreSQL Profile

Configured in `src/main/resources/application-postgres.properties` with **no committed credentials**:

| Environment Variable | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/peer_tutoring_exchange` | JDBC connection URL |
| `DB_USERNAME` | *(empty)* | Database username |
| `DB_PASSWORD` | *(empty)* | Database password |
| `JPA_DDL_AUTO` | `update` | Hibernate DDL strategy |

Run with PostgreSQL on PowerShell:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/peer_tutoring_exchange"
$env:DB_USERNAME="your_user"
$env:DB_PASSWORD="your_password"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=postgres"
```

---

## Running & Testing (Windows PowerShell)

### Start the Application

```powershell
.\mvnw.cmd spring-boot:run
```

Or build and run the packaged JAR:

```powershell
.\mvnw.cmd package -DskipTests
java -jar target\peer-tutoring-exchange-0.0.1-SNAPSHOT.jar
```

The API listens on `http://localhost:8080` by default.

### Run Automated Tests

```powershell
.\mvnw.cmd test
```

*(You can also run `.\mvnw.cmd clean test`; if an IDE or file indexer momentarily holds a lock inside `target/`, close the locking process or run `.\mvnw.cmd test`.)*

---

## API Endpoints

### TutorProfile (`/api/profiles`)

| Method | Endpoint | Controller Method | Success Status |
| --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `201 Created` |
| `GET` | `/api/profiles` | `findAll` | `200 OK` |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` |
| `GET` | `/api/profiles/search?tag={tag}` | `searchByTag` | `200 OK` |

### TutoringOffer (`/api/listings`)

| Method | Endpoint | Controller Method | Success Status |
| --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | `201 Created` |
| `GET` | `/api/listings` | `findAll` | `200 OK` |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` |
| `GET` | `/api/listings/search?tag={tag}` | `searchByTag` | `200 OK` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` |

### HTTP Error Status Codes

| Scenario | Status |
| --- | --- |
| Invalid request body, missing required field, blank tag element, or blank `tag` query parameter | `400 Bad Request` |
| Unknown `TutorProfile` ID | `404 Not Found` |
| Unknown `TutoringOffer` ID | `404 Not Found` |
| Offer `POST`/`PUT`/`PATCH` references a nonexistent `ownerId` | `404 Not Found` |
| `GET /api/listings/by-owner/{ownerId}` for an unknown `ownerId` | `404 Not Found` |
| Duplicate tutor contact email (case-insensitive) on `POST`, `PUT`, or `PATCH` | `409 Conflict` |
| Tag search with no matches | `200 OK` with `[]` |
| `by-owner` lookup for an existing tutor with no listings | `200 OK` with `[]` |

Error responses include clear `message` details via Spring Boot 4's `spring.web.error.include-message=always` and `spring.web.error.include-binding-errors=always`.

---

## DTO Design

Entities (`TutorProfile`, `TutoringOffer`) never cross the controller boundary. All DTO mapping happens in the service layer inside `@Transactional` boundaries.

### TutorProfile DTOs

- **`TutorProfileCreateRequest` / `TutorProfileReplaceRequest`**:
  - `tutorName` (`String`, required, non-blank, max 120)
  - `email` (`String`, required, valid email, max 254, unique case-insensitively)
  - `bio` (`String`, required, non-blank, max 1000)
  - `tags` (`Set<String>`, required — pass `[]` for none; elements must be non-blank, max 50)
- **`TutorProfilePatchRequest`**:
  - All fields optional (`null` = omitted, leaves existing value unchanged)
  - If supplied as non-null, strings must not be blank (email must also be valid), and tag elements must not be blank
  - Supplying `tags: []` clears existing tags
- **`TutorProfileResponse`**:
  - `id`, `tutorName`, `email`, `bio`, `tags` (`List<String>`), `createdAt`, `updatedAt`

### TutoringOffer DTOs

- **`TutoringOfferCreateRequest` / `TutoringOfferReplaceRequest`**:
  - `title` (`String`, required, non-blank, max 150)
  - `description` (`String`, required, non-blank, max 2000)
  - `tags` (`Set<String>`, required — pass `[]` for none; elements must be non-blank, max 50)
  - `ownerId` (`Long`, required, positive, must reference an existing `TutorProfile`)
- **`TutoringOfferPatchRequest`**:
  - All fields optional (`null` = omitted, leaves existing value unchanged)
  - If supplied as non-null, strings must not be blank, `ownerId` must be positive and refer to an existing `TutorProfile`, and tag elements must not be blank
  - Supplying `tags: []` clears existing tags
- **`TutoringOfferResponse`**:
  - `id`, `title`, `description`, `tags` (`List<String>`), `ownerId`, `ownerName`, `createdAt`, `updatedAt`
  - Flattens the owner reference to `ownerId` and `ownerName` so recursive entity JSON cannot occur.

---

## Persistence, Tag Search, and Update Rules

### JPA Relationships & Persistence

- **`TutorProfile`** stores subject tags using `@ElementCollection` backed by the `tutor_profile_tags` join table (`LinkedHashSet<String>` for deterministic ordering and deduplication).
- **`TutoringOffer`** stores topic tags using `@ElementCollection` backed by `tutoring_offer_tags`, and links to its owning tutor via:
  ```java
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "owner_id", nullable = false)
  private TutorProfile owner;
  ```
- Keeping the field name `owner` allows `TutoringOfferRepository.findByOwner_Id(Long ownerId)` to query the real foreign-key relationship directly.
- Timestamps (`createdAt`, `updatedAt`) are server-controlled and truncated to microseconds (`ChronoUnit.MICROS`) to match H2/PostgreSQL `TIMESTAMP` precision consistently across responses.

### Case-Insensitive Email Uniqueness

- Emails are trimmed and lowercased (`Locale.ROOT`) before saving.
- The `email` column has a database `UNIQUE` constraint.
- `TutorProfileRepository.findByEmailIgnoreCase` checks uniqueness on create, replace, and patch (allowing a profile to keep its own email). Conflicts return `409 Conflict`.

### Tag Search Implementation

Both repositories use custom JPQL with `DISTINCT`, `LOWER(...)`, and a bound `:tag` parameter for exact, case-insensitive tag matching (no substring matches and no duplicate rows):

```java
@Query("SELECT DISTINCT p FROM TutorProfile p JOIN p.tags t WHERE LOWER(t) = LOWER(:tag) ORDER BY p.id")
List<TutorProfile> findDistinctByTag(@Param("tag") String tag);
```

```java
@Query("SELECT DISTINCT o FROM TutoringOffer o JOIN o.tags t WHERE LOWER(t) = LOWER(:tag) ORDER BY o.id")
List<TutoringOffer> findDistinctByTag(@Param("tag") String tag);
```

Tags are normalized (trimmed and lowercased) on write and on search.

### `PUT` vs `PATCH` Behaviour

- **`PUT` (Full Replacement)**: All editable fields must be supplied. Replaces the existing record while preserving its generated `id` and `createdAt`, and updating `updatedAt`.
- **`PATCH` (Partial Update)**:
  - **Omitted or explicit `null` field**: Treated as omitted and leaves the existing value untouched.
  - **Blank string (e.g. `""` or `"   "`)**: Rejected with `400 Bad Request`.
  - **Empty array `tags: []`**: Explicitly clears existing tags.
  - **`updatedAt` handling**: Updated **only** when at least one field value actually changes. Sending `{}` or identical values leaves `updatedAt` unchanged.
  - **`id` and `createdAt`**: Always preserved.

---

## Sample Workflow (Asha Rao)

### 1. Create Asha Rao (`POST /api/profiles`)

Request:
```json
{
  "tutorName": "Asha Rao",
  "email": "asha@example.test",
  "bio": "Teaches Java to beginners",
  "tags": ["java"]
}
```

Response (`201 Created`):
```json
{
  "id": 1,
  "tutorName": "Asha Rao",
  "email": "asha@example.test",
  "bio": "Teaches Java to beginners",
  "tags": ["java"],
  "createdAt": "2026-12-25T22:22:34.569893",
  "updatedAt": "2026-12-25T22:22:34.569893"
}
```

### 2. Create Tutoring Offer (`POST /api/listings`)

Request:
```json
{
  "title": "Java collections practice",
  "description": "Beginner exercises on lists and maps",
  "tags": ["collections"],
  "ownerId": 1
}
```

Response (`201 Created`):
```json
{
  "id": 1,
  "title": "Java collections practice",
  "description": "Beginner exercises on lists and maps",
  "tags": ["collections"],
  "ownerId": 1,
  "ownerName": "Asha Rao",
  "createdAt": "2026-12-25T22:22:34.745936",
  "updatedAt": "2026-12-25T22:22:34.745936"
}
```

### 3. Search Tutor by Tag

`GET /api/profiles/search?tag=java` → `200 OK` returning Asha Rao.

### 4. Search Offer by Tag

`GET /api/listings/search?tag=collections` → `200 OK` returning *Java collections practice*.

### 5. Retrieve Offers by Owner

`GET /api/listings/by-owner/1` → `200 OK` returning Asha Rao's *Java collections practice* listing through the persisted JPA `@ManyToOne` relationship.

---

## Postman Collection

Import `PeerTutoringExchange.postman_collection.json` from the project root into Postman.

- Collection variable `baseUrl` defaults to `http://localhost:8080`.
- `01 - Create Profile` automatically stores `{{profileId}}`.
- `01 - Create Offer` automatically stores `{{offerId}}`.
- All 22 requests (10 `TutorProfile` + 12 `TutoringOffer`) include status and response assertions and are numbered in execution order.
- To re-run the collection cleanly against the persistent file-backed H2 database, stop the app, delete `./data/`, and restart the app.

---

## Verification Results

1. **Automated Integration Tests (`.\mvnw.cmd test`)** — Executed against isolated in-memory H2 (`test` profile):
   - `PeerTutoringExchangeApplicationTests`: 1 passed
   - `TutorProfileIntegrationTests`: 6 passed (create/retrieve/list, `PUT` replacement & timestamp preservation, `PATCH` partial/null/no-op/empty-tags, case-insensitive exact & distinct tag search, case-insensitive duplicate email `409` on `POST`/`PUT`/`PATCH`, unknown ID `404` & invalid payload `400`)
   - `TutoringOfferIntegrationTests`: 5 passed (complete Asha Rao workflow, retrieve/list/`PUT` replace with owner change, `PATCH` partial/null/no-op/empty-tags/owner transfer, case-insensitive exact & distinct tag search, existing owner with no offers `200 []`, unknown owner `404`, unknown offer `404`, invalid payload `400`)
   - Total: **12 tests run, 0 failures, 0 errors, 0 skipped**.
2. **Live Application & Restart Persistence Check** — Verified with the packaged JAR against the file-backed H2 database (`./data/peer-tutoring-exchange.mv.db`):
   - Started the app, created Asha Rao (`201`) and *Java collections practice* (`201`), verified duplicate email (`409`), unknown profile (`404` with clear `message`), and invalid request (`400`).
   - Immediately stopped the JVM process and restarted a fresh JVM process against the same H2 file.
   - Confirmed both the `TutorProfile` and `TutoringOffer` records (and their owner relationship) survived the restart (`WRITE_DELAY=0` ensured immediate disk durability even on an abrupt stop).
3. **Remaining Incomplete Items**:
   - None for Lab 02. Git repository initialization and remote push to GitHub are intentionally left for the student so no existing Lab 01 repository is affected.
