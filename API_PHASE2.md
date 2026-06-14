# ResortOps — Phase 2 API (User Management & Ownership)

Phase 2 introduces **User Management** and wires **ownership** into the existing
Asset and Incident modules: every asset and incident now records the user who
created it.

> Scope note: authentication, authorization, roles, JWT, and permissions are
> **out of scope** for this phase. Endpoints are open (see `SecurityConfig`).

## Base URL

```
http://localhost:8080/maintenance
```

(`server.port=8080`, `server.servlet.context-path=/maintenance`)

All resource paths below are relative to this base, e.g. the users collection is
`http://localhost:8080/maintenance/api/v1/users`.

## Conventions

- Timestamps (`createdAt`, `updatedAt`) are **epoch milliseconds** (`Long`),
  matching the existing Asset/Incident modules.
- `PUT` updates are **partial** — only the fields present (non-null) in the body
  are applied.
- Errors share one envelope (see [Error responses](#error-responses)).

---

## User

### Entity / fields

| Field         | Type      | Notes                                  |
|---------------|-----------|----------------------------------------|
| `id`          | Long      | Auto-generated                         |
| `firstName`   | String    | Required                               |
| `lastName`    | String    | Required                               |
| `email`       | String    | Required, **unique**, validated format |
| `phoneNumber` | String    | Optional (max 30 chars)                |
| `isActive`    | Boolean   | Defaults to `true`; soft-delete flag   |
| `createdAt`   | Long      | Epoch millis, set on create            |
| `updatedAt`   | Long      | Epoch millis, set on update            |

**Soft delete:** `DELETE` does not remove the row — it sets `isActive = false`.
This keeps the creator reference intact on every asset/incident the user owns.
The list endpoint returns active users only; `GET /{id}` still returns a
deactivated user (so it can be inspected or reactivated via `PUT`).

> **Future-ready:** the entity is shaped so `role`, `password`, `accountStatus`,
> `lastLogin`, and `notificationPreferences` can be added later without
> restructuring (declare the field, add a column, expose it in the DTOs). None
> are implemented now.

### Endpoints

| Method   | Path                  | Description                       |
|----------|-----------------------|-----------------------------------|
| `POST`   | `/api/v1/users`       | Create user                       |
| `GET`    | `/api/v1/users`       | List users (paged, sorted, active)|
| `GET`    | `/api/v1/users/{id}`  | Get one user                      |
| `PUT`    | `/api/v1/users/{id}`  | Update user (partial)             |
| `DELETE` | `/api/v1/users/{id}`  | Soft-delete (deactivate) user     |

---

### Create user

`POST /api/v1/users` → `201 Created`

Request:
```json
{
  "firstName": "Sarah",
  "lastName": "Chen",
  "email": "sarah.chen@resortops.com",
  "phoneNumber": "+1-555-0142"
}
```

Response `201`:
```json
{
  "id": 1,
  "firstName": "Sarah",
  "lastName": "Chen",
  "email": "sarah.chen@resortops.com",
  "phoneNumber": "+1-555-0142",
  "isActive": true,
  "createdAt": 1749816000000,
  "updatedAt": 1749816000000
}
```

Duplicate email → `409 Conflict`:
```json
{
  "timestamp": "2026-06-13T10:00:00",
  "status": 409,
  "error": "Conflict",
  "message": "Email already in use: sarah.chen@resortops.com"
}
```

---

### List users (pagination & sorting)

`GET /api/v1/users` → `200 OK`

Query parameters (Spring `Pageable`):

| Param  | Default  | Example                      |
|--------|----------|------------------------------|
| `page` | `0`      | `?page=1` (zero-based)       |
| `size` | `20`     | `?size=10`                   |
| `sort` | `id,asc` | `?sort=lastName,asc` (repeatable: `?sort=lastName,asc&sort=email,desc`) |

Example: `GET /api/v1/users?page=0&size=2&sort=lastName,asc`

Response `200`:
```json
{
  "content": [
    {
      "id": 1,
      "firstName": "Sarah",
      "lastName": "Chen",
      "email": "sarah.chen@resortops.com",
      "phoneNumber": "+1-555-0142",
      "isActive": true,
      "createdAt": 1749816000000,
      "updatedAt": 1749816000000
    },
    {
      "id": 2,
      "firstName": "Mike",
      "lastName": "Torres",
      "email": "mike.torres@resortops.com",
      "phoneNumber": null,
      "isActive": true,
      "createdAt": 1749816100000,
      "updatedAt": 1749816100000
    }
  ],
  "page": 0,
  "size": 2,
  "totalElements": 5,
  "totalPages": 3,
  "first": true,
  "last": false
}
```

---

### Get user

`GET /api/v1/users/1` → `200 OK` (same shape as the create response).
Unknown id → `404 Not Found`.

### Update user

`PUT /api/v1/users/1` → `200 OK`. Partial — send only what changes.

Request:
```json
{
  "phoneNumber": "+1-555-9999",
  "isActive": false
}
```

Changing `email` to one already in use → `409 Conflict`.

### Delete (soft) user

`DELETE /api/v1/users/1` → `204 No Content`. The user is deactivated
(`isActive = false`), not removed.

---

## Asset ownership

**Change:** `Asset` gains a required creator (`createdBy` → a `User`,
many assets to one user). Creation requires `createdById`; the response embeds a
`creator` summary.

### Create asset

`POST /api/v1/assets` → `201 Created`

Request (note the new required `createdById`):
```json
{
  "name": "Lobby AC Unit",
  "category": "HVAC",
  "location": "Main Lobby",
  "description": "Central air handler for the lobby",
  "installationDate": 1700000000000,
  "status": "ACTIVE",
  "createdById": 1
}
```

Response `201`:
```json
{
  "id": 10,
  "name": "Lobby AC Unit",
  "category": "HVAC",
  "location": "Main Lobby",
  "description": "Central air handler for the lobby",
  "installationDate": 1700000000000,
  "status": "ACTIVE",
  "creator": {
    "id": 1,
    "firstName": "Sarah",
    "lastName": "Chen",
    "email": "sarah.chen@resortops.com"
  },
  "createdAt": 1749816200000,
  "updatedAt": 1749816200000
}
```

- Missing `createdById` → `400 Bad Request` (`createdById: Creator (createdById) is required`).
- `createdById` referring to a non-existent user → `404 Not Found`
  (`User not found with id: 999`).
- The creator is **immutable**: `PUT /api/v1/assets/{id}` does not change it.
  `GET` responses (single and list) include the same `creator` block.

---

## Incident ownership

**Change:** `Incident.createdBy` was a loose `Long`; it is now a required `User`
relationship (many incidents to one user). The request field is `createdById`
(was `createdBy`), and the response exposes a `creator` summary (replacing the
old `createdBy` number).

### Create incident

`POST /api/v1/incidents` → `201 Created`

Request:
```json
{
  "title": "AC not cooling in Lobby",
  "description": "Guests reporting warm air since 8am.",
  "priority": "HIGH",
  "assetId": 10,
  "createdById": 1
}
```

Response `201`:
```json
{
  "id": 100,
  "title": "AC not cooling in Lobby",
  "description": "Guests reporting warm air since 8am.",
  "priority": "HIGH",
  "status": "REPORTED",
  "assetId": 10,
  "assetName": "Lobby AC Unit",
  "creator": {
    "id": 1,
    "firstName": "Sarah",
    "lastName": "Chen",
    "email": "sarah.chen@resortops.com"
  },
  "assignedTechnicianId": null,
  "createdAt": 1749816300000,
  "updatedAt": 1749816300000
}
```

- Missing `createdById` → `400 Bad Request`.
- Unknown `createdById` or `assetId` → `404 Not Found`.
- Creator is immutable on `PUT`; `assignedTechnicianId` remains a plain id and is
  unchanged in this phase.

---

## Error responses

All errors use this envelope (from `GlobalExceptionHandler`):

```json
{
  "timestamp": "2026-06-13T10:00:00",
  "status": 404,
  "error": "Not Found",
  "message": "User not found with id: 999"
}
```

| Status | When                                                                 |
|--------|----------------------------------------------------------------------|
| `400`  | Validation failure (missing/invalid field)                           |
| `404`  | Referenced resource not found (`User`, `Asset`, `Incident`)          |
| `409`  | Business rule violation (e.g. duplicate email)                       |
| `500`  | Unexpected error                                                     |

---

## Database / migrations

The schema is owned by `src/main/resources/data.sql`
(`spring.sql.init.mode=always`, Hibernate `ddl-auto=none`).

- **Fresh database:** `data.sql` creates `Users` first, then `Asset` and
  `Incident` with their `CREATED_BY` columns + foreign keys to `Users(ID)`.
  Nothing to do beyond starting the app.
- **Existing database** (already holding Asset/Incident data): run the one-off
  script once — `data.sql`'s `CREATE TABLE IF NOT EXISTS` won't alter existing
  tables:

  ```bash
  mysql -u root -p imp < src/main/resources/migration/V2__user_management.sql
  ```

  It creates `Users`, inserts a `system@resortops.local` placeholder owner,
  backfills existing rows, then enforces `NOT NULL` + the foreign keys.

### Quick start (fresh DB)

```bash
# 1. start the app (creates the schema)
./mvnw spring-boot:run

# 2. create a user
curl -X POST http://localhost:8080/maintenance/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"Sarah","lastName":"Chen","email":"sarah.chen@resortops.com"}'

# 3. create an asset owned by that user (id 1)
curl -X POST http://localhost:8080/maintenance/api/v1/assets \
  -H 'Content-Type: application/json' \
  -d '{"name":"Lobby AC Unit","status":"ACTIVE","createdById":1}'

# 4. create an incident on that asset, by that user
curl -X POST http://localhost:8080/maintenance/api/v1/incidents \
  -H 'Content-Type: application/json' \
  -d '{"title":"AC not cooling","priority":"HIGH","assetId":1,"createdById":1}'
```
