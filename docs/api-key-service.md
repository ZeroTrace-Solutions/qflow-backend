# API Key Service

Manages long-lived `X-API-Key` credentials owned by tutors for AI agents and external integrations, operating alongside JWT Bearer authentication.

## Business Logic

- Each API key belongs to an owning tutor (`owner_id`, `owner_email`) and carries a comma-separated role list (defaulting to the owner's roles or `ROLE_TEACHER`).
- Raw keys use the format `qf_<base64url-32-random-bytes>` and are returned **once** on creation. They are never stored in the database or returned again.
- Only the **HMAC-SHA256 hash** (using the server-side `API_KEY_PEPPER`) and a short **prefix** (first 12 characters) are persisted.
- Keys can have an optional future `expires_at` timestamp and can be manually revoked (`active = false`).
- Every successful authentication updates `last_used_at` for auditing.

## Service Logic

- **Class:** `tech.ztsolutions.qflow.security.ApiKeyService`
- **Filter:** `tech.ztsolutions.qflow.security.ApiKeyAuthenticationFilter` (`OncePerRequestFilter`)
- **Key Methods:**
  - `hashKey(String rawApiKey)` — Computes hex-encoded HMAC-SHA256 digest using `app.security.api-key-pepper`.
  - `createKey(AuthenticatedTeacher owner, CreateApiKeyRequest request)` — Validates `expiresAt` is in the future, generates a random key, hashes it, normalizes roles (`ROLE_` prefix), persists `ApiKey`, and returns `CreatedApiKeyResponse(apiKey, rawKey)`.
  - `listKeys(UUID ownerId)` — Returns all keys owned by the tutor ordered by `created_at DESC` (masked/prefix only).
  - `revokeKey(UUID ownerId, UUID keyId)` — Ensures ownership, sets `active = false`, saves, and returns `ApiKeyResponse`.
  - `authenticate(String rawApiKey)` — Hashes the incoming key, queries `findActiveByKeyHash(hash, now)`, updates `last_used_at`, and builds an `AuthenticatedTeacher` with `AuthMethod.API_KEY`.
- **Fail-fast:** Startup fails if `API_KEY_PEPPER` is blank.

## Tables and Repositories

- **Migration:** `V2__create_api_keys.sql`
- **Table:** `api_keys`
  - `id` (`UUID`, PK)
  - `owner_id` (`UUID`, NOT NULL, indexed)
  - `owner_email` (`VARCHAR(255)`, NOT NULL)
  - `name` (`VARCHAR(100)`, NOT NULL)
  - `key_prefix` (`VARCHAR(16)`, NOT NULL)
  - `key_hash` (`VARCHAR(64)`, NOT NULL, UNIQUE, indexed)
  - `roles` (`VARCHAR(255)`, NOT NULL, default `'ROLE_TEACHER'`)
  - `active` (`BOOLEAN`, NOT NULL, default `TRUE`)
  - `expires_at` (`TIMESTAMPTZ`, nullable)
  - `last_used_at` (`TIMESTAMPTZ`, nullable)
  - `created_at`, `updated_at` (`TIMESTAMPTZ`, NOT NULL)
- **Entity:** `tech.ztsolutions.qflow.security.ApiKey` (extends `BaseEntity`)
- **Repository:** `tech.ztsolutions.qflow.security.ApiKeyRepository`
  - `findActiveByKeyHash(String keyHash, Instant now)`
  - `findAllByOwnerIdOrderByCreatedAtDesc(UUID ownerId)`
  - `findByIdAndOwnerId(UUID id, UUID ownerId)`

## Controller and Endpoints

- **Controller:** `tech.ztsolutions.qflow.security.ApiKeyController`
- **Base Path:** `/api/v1/api-keys` (requires authentication)

| Method | Path | Description | Status |
| --- | --- | --- | --- |
| `POST` | `/api/v1/api-keys` | Create a new API key (raw key returned once) | `201 Created` |
| `GET` | `/api/v1/api-keys` | List caller's API keys (masked/prefix only) | `200 OK` |
| `DELETE` | `/api/v1/api-keys/{id}` | Revoke an API key owned by the caller | `200 OK` |

## Expected Errors

| HTTP Status | Trigger |
| --- | --- |
| `400 Bad Request` | Missing/blank `name`, `name` > 100 chars, or `expiresAt` in the past |
| `401 Unauthorized` | Missing/invalid JWT or invalid/revoked/expired `X-API-Key` |
| `404 Not Found` | Revoking a key ID that does not exist or belongs to another tutor |

## Example Usage

### Create API Key

```bash
curl -X POST http://localhost:8080/api/v1/api-keys \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Question Generator Agent",
    "expiresAt": "2027-12-31T23:59:59Z",
    "roles": ["TEACHER"]
  }'
```

Response (`201 Created`):

```json
{
  "apiKey": {
    "id": "b1a7e2c0-7c4d-4e92-9f4e-6d92f2d4b001",
    "name": "Question Generator Agent",
    "keyPrefix": "qf_AbCdEfGh1",
    "roles": "ROLE_TEACHER",
    "active": true,
    "expiresAt": "2027-12-31T23:59:59Z",
    "lastUsedAt": null,
    "createdAt": "2026-12-30T05:00:00Z"
  },
  "rawKey": "qf_AbCdEfGh1234567890..."
}
```

### Use API Key on Protected Endpoints

```bash
curl http://localhost:8080/api/v1/exams \
  -H "X-API-Key: qf_AbCdEfGh1234567890..."
```

### Revoke API Key

```bash
curl -X DELETE http://localhost:8080/api/v1/api-keys/b1a7e2c0-7c4d-4e92-9f4e-6d92f2d4b001 \
  -H "Authorization: Bearer <JWT_TOKEN>"
```
