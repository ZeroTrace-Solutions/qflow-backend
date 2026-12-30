# Image Service

Handles image upload, metadata lookup, and deletion for exams, questions, and options, backed by a pluggable `ImageStorageProvider` (Cloudinary in production, safe local no-op fallback in dev when unconfigured).

## Business Logic

- Allowed MIME types: `image/jpeg`, `image/png`, `image/webp`, `image/gif`.
- Maximum file size: **5 MB** (`5 * 1024 * 1024` bytes).
- Empty files and unsupported MIME types are rejected before touching remote storage.
- If persisting metadata to PostgreSQL fails after a successful remote upload, the service attempts a best-effort remote delete to avoid orphaned files.
- When `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, and `CLOUDINARY_API_SECRET` are all set, `CloudinaryStorageProvider` is used; otherwise `LocalNoopStorageProvider` is used automatically for local development/testing.

## Service Logic

- **Class:** `tech.ztsolutions.qflow.image.ImageService`
- **Providers:**
  - `ImageStorageProvider` — abstraction with `upload(filename, contentType, bytes)` and `delete(storageKey)`.
  - `CloudinaryStorageProvider` — calls Cloudinary REST API (`/v1_1/{cloudName}/image/upload` and `/image/destroy`) with SHA-1 signed requests using Java 21 `HttpClient` (no heavy SDK dependency).
  - `LocalNoopStorageProvider` — returns a deterministic placeholder URL (`https://local.qflow.invalid/local/<uuid>`) and skips remote deletion.
- **Key Methods:**
  - `upload(MultipartFile file)` — Validates file, uploads via active provider, persists `Image`, rolls back storage on DB failure, returns `ImageResponse`.
  - `getById(UUID id)` / `getEntityById(UUID id)` — Fetches metadata or entity by ID.
  - `delete(UUID id)` — Deletes the `Image` DB record and performs a safe remote cleanup.

## Tables and Repositories

- **Migration:** `V3__create_core_schema.sql`
- **Table:** `images`
  - `id` (`UUID`, PK)
  - `image_url` (`VARCHAR(2048)`, NOT NULL)
  - `storage_key` (`VARCHAR(512)`, nullable)
  - `created_at` (`TIMESTAMPTZ`, NOT NULL, default `now()`)
- **Entity:** `tech.ztsolutions.qflow.domain.entity.Image`
- **Repository:** `tech.ztsolutions.qflow.domain.repository.ImageRepository` (standard `JpaRepository<Image, UUID>`)
- **Referenced by:** `exams.image_id`, `questions.image_id`, `options.image_id` (`ON DELETE SET NULL`).

## Controller and Endpoints

- **Controller:** `tech.ztsolutions.qflow.image.ImageController`
- **Base Path:** `/api/v1/images` (requires authentication)

| Method | Path | Description | Status |
| --- | --- | --- | --- |
| `POST` | `/api/v1/images` | Upload multipart image (`file` field) | `201 Created` |
| `GET` | `/api/v1/images/{id}` | Retrieve image metadata | `200 OK` |
| `DELETE` | `/api/v1/images/{id}` | Delete image record and remote object | `204 No Content` |

## Expected Errors

| HTTP Status | Trigger |
| --- | --- |
| `400 Bad Request` | Empty file, file > 5 MB, or unsupported MIME type |
| `401 Unauthorized` | Unauthenticated request |
| `404 Not Found` | Image ID does not exist |
| `409 Conflict` | Cloudinary API failure / misconfigured response |

## Example Usage

### Upload Image

```bash
curl -X POST http://localhost:8080/api/v1/images \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -F "file=@diagram.png;type=image/png"
```

Response (`201 Created`):

```json
{
  "id": "e62f3b11-1188-4f6a-a7a0-6e898a2b1c40",
  "imageUrl": "https://res.cloudinary.com/demo/image/upload/v1/qflow/abc.png",
  "storageKey": "qflow/abc",
  "createdAt": "2026-12-30T05:00:00Z"
}
```

### Delete Image

```bash
curl -X DELETE http://localhost:8080/api/v1/images/e62f3b11-1188-4f6a-a7a0-6e898a2b1c40 \
  -H "Authorization: Bearer <JWT_TOKEN>"
```
