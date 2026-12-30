# Auth Service

Handles tutor and student account registration (sign up), email/password login (JWT issuance), and current user profile lookup.

## Business Logic

- Accounts are stored in `users` with a paired profile row in either `tutors` (`ROLE_TEACHER`, `ROLE_TUTOR`) or `students` (`ROLE_STUDENT`).
- Emails are normalized to lowercase and trimmed before storage and lookup.
- Both `email` and `username` must be unique (`409 Conflict` if duplicated).
- Passwords are hashed with `BCryptPasswordEncoder` (minimum 8 characters on register).
- Soft-deleted users (`deleted_at IS NOT NULL`) cannot log in.
- Issued JWT tokens are valid for **24 hours** (`expiresInSeconds: 86400`).

## Service Logic

- **Class:** `tech.ztsolutions.qflow.auth.AuthService`
- **Key Methods:**
  - `register(RegisterRequest request)` — Validates uniqueness, creates `User` + `Tutor`/`Student`, issues JWT, returns `AuthResponse`.
  - `login(LoginRequest request)` — Verifies credentials against BCrypt hash, resolves role & display name, issues JWT.
  - `getCurrentUser(UUID userId)` — Returns `AuthUserResponse` for the authenticated principal.

## Tables and Repositories

- **Migration:** `V3__create_core_schema.sql`
- **Tables:** `users`, `tutors`, `students`
- **Repositories:** `UserRepository` (`findByEmail`, `findByUsername`), `TutorRepository`, `StudentRepository`

## Controller and Endpoints

- **Controller:** `tech.ztsolutions.qflow.auth.AuthController`
- **Base Path:** `/api/v1/auth`

| Method | Path | Auth | Description | Status |
| --- | --- | --- | --- | --- |
| `POST` | `/api/v1/auth/register` | Public | Sign up as `TUTOR` or `STUDENT` and receive JWT | `201 Created` |
| `POST` | `/api/v1/auth/login` | Public | Log in with email & password and receive JWT | `200 OK` |
| `GET` | `/api/v1/auth/me` | Required | Return current authenticated user profile | `200 OK` |

## Expected Errors

| HTTP Status | Trigger |
| --- | --- |
| `400 Bad Request` | Invalid email, short password (< 8 chars), missing `username`/`name`/`role` |
| `401 Unauthorized` | Wrong email/password on login, or unauthenticated request to `/me` |
| `409 Conflict` | Email already registered or username already taken |

## Example Usage

### Register (Sign Up)

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "prof_ada",
    "email": "ada@ztsolutions.tech",
    "password": "StrongPassword123!",
    "name": "Ada Lovelace",
    "role": "TUTOR"
  }'
```

### Login

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "ada@ztsolutions.tech",
    "password": "StrongPassword123!"
  }'
```

Response (`200 OK`):

```json
{
  "accessToken": "<JWT_TOKEN>",
  "tokenType": "Bearer",
  "expiresInSeconds": 86400,
  "user": {
    "id": "c7a1f3d0-2211-4b55-9a88-112233445566",
    "username": "prof_ada",
    "email": "ada@ztsolutions.tech",
    "name": "Ada Lovelace",
    "roles": ["ROLE_TEACHER", "ROLE_TUTOR"]
  }
}
```
