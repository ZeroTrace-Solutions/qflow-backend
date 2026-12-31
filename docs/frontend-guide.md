# Frontend Integration Guide

> **API Version:** `v1` | **Last Updated:** `2026-12-31` (`v1.3.0`)

Everything the frontend team needs to integrate with the **QFlow Backend** REST API and WebSocket broker.

This guide is designed to be **append-only across releases**: add new feature sections above **Changelog**, and record breaking or additive changes at the bottom under **Changelog**.

## Base URLs & Docs

| Environment | Base URL | Swagger UI | OpenAPI JSON |
| --- | --- | --- | --- |
| Local Dev | `http://localhost:8080` | `http://localhost:8080/swagger-ui.html` | `http://localhost:8080/v3/api-docs` |
| Production | `https://api-qflow.ztsolutions.tech` _(update to your VPS domain)_ | Disabled in `prod` | Disabled in `prod` |

All REST routes are prefixed with `/api/v1`.

## CORS

Default allowed origins:
- `http://localhost:3000`
- `https://qflow.ztsolutions.tech`

Allowed methods: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`  
Allowed headers: `Authorization`, `Content-Type`, `X-API-Key`, `X-Requested-With`  
Exposed headers: `Authorization`  
Credentials: enabled (`allowCredentials: true`)

## Authentication

| Client | Header | Example |
| --- | --- | --- |
| Dashboard (Tutor / Student) | `Authorization` | `Authorization: Bearer <JWT_TOKEN>` |
| AI Agent / External Integration | `X-API-Key` | `X-API-Key: qf_...` |

### Sign Up, Login & Current User (`/api/v1/auth`)

Public endpoints: `POST /api/v1/auth/register` and `POST /api/v1/auth/login`.  
Authenticated endpoint: `GET /api/v1/auth/me`.

```ts
export type AccountRole = "TUTOR" | "STUDENT";

export interface RegisterRequest {
  username: string;   // 3..100 chars, unique
  email: string;      // valid email, unique
  password: string;   // min 8 chars
  name: string;       // full display name
  dob?: string;       // optional ISO date (YYYY-MM-DD)
  role: AccountRole;
}

export interface LoginRequest {
  email?: string;     // provide email OR username
  username?: string;  // students (and tutors) can log in by username
  password: string;
}

export interface AuthUserResponse {
  id: string;
  username: string;
  email: string;
  name: string;
  roles: string[];    // e.g. ["ROLE_TEACHER", "ROLE_TUTOR"] or ["ROLE_STUDENT"]
}

export interface AuthResponse {
  accessToken: string;
  tokenType: "Bearer";
  expiresInSeconds: number; // 86400 (24h)
  user: AuthUserResponse;
}
```

```ts
// Sign up
const auth = await apiFetch<AuthResponse>("/auth/register", {
  method: "POST",
  body: JSON.stringify({
    username: "prof_ada",
    email: "ada@ztsolutions.tech",
    password: "StrongPassword123!",
    name: "Ada Lovelace",
    role: "TUTOR",
  }),
});

// Log in
const session = await apiFetch<AuthResponse>("/auth/login", {
  method: "POST",
  body: JSON.stringify({
    email: "ada@ztsolutions.tech",
    password: "StrongPassword123!",
  }),
});

// Store session.accessToken and pass it to apiFetch(..., session.accessToken)
const me = await apiFetch<AuthUserResponse>("/auth/me", {}, session.accessToken);
```

## Standard Response Shapes

### Pagination (`PageResponse<T>`)

Query parameters: `?page=0&size=20&sort=createdAt,desc`

```ts
export interface PageResponse<T> {
  content: T[];
  page: number;          // 0-indexed
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}
```

### Errors (`ErrorResponse`)

Every error (`400`, `401`, `403`, `404`, `409`, `500`) returns:

```ts
export interface FieldErrorDetail {
  field: string;
  message: string;
}

export interface ErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors: FieldErrorDetail[];
}
```

| Status | Meaning in QFlow |
| --- | --- |
| `400` | Validation error (`fieldErrors`), invalid schedule (`endDate < startDate`), invalid `Choices`/`TrueFalse` options, invalid file type/size |
| `401` | Missing/expired JWT or invalid/revoked `X-API-Key` |
| `403` | Tutor/student does not own the requested resource |
| `404` | Entity not found (exam, question, option, attempt, image, share code, API key) |
| `409` | Exam not started/ended, retry disabled (`retriable: false`), attempt already graded, or time limit expired |

## TypeScript Types (Match Backend DTOs)

```ts
export type QuestionType = "Choices" | "TrueFalse" | "Written";
export type AttemptStatus = "IN_PROGRESS" | "SUBMITTED" | "GRADED";

export interface ImageResponse {
  id: string;
  imageUrl: string;
  storageKey: string | null;
  createdAt: string;
}

export interface ExamResponse {
  id: string;
  title: string;
  description: string | null;
  shareCode: string | null;
  imageId: string | null;
  imageUrl: string | null;
  startDate: string | null;
  endDate: string | null;
  durationSeconds: number | null;
  durationMins: number | null;
  retriable: boolean;
  createdById: string;
  createdAt: string;
  updatedAt: string;
}

export interface OptionResponse {
  id: string;
  body: string;
  correct: boolean;      // always false when includeAnswers=false
  point: number;         // always 0 when includeAnswers=false
  imageId: string | null;
  imageUrl: string | null;
}

export interface QuestionResponse {
  id: string;
  type: QuestionType;
  body: string;
  imageId: string | null;
  imageUrl: string | null;
  points: number;
  options: OptionResponse[];
}

export interface ExamQuestionResponse {
  position: number;
  question: QuestionResponse;
}

export interface AttemptResponse {
  id: string;
  examId: string;
  studentId: string;
  attemptNumber: number;
  status: AttemptStatus;
  score: number;
  startedAt: string;
  submittedAt: string | null;
}

export interface AnswerResponse {
  id: string;
  attemptId: string;
  questionId: string;
  optionId: string | null; // null = skipped
  score: number;
  createdAt: string;
}

export interface LeaderBoardEntryResponse {
  examId: string;
  studentId: string;
  studentName: string;
  bestAttemptId: string | null;
  score: number;
  timeTakenMins: number | null;
  loggedIn: string | null;
  finishedIn: string | null;
}
```

## Minimal Fetch Client

```ts
const API_BASE = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080/api/v1";

export class ApiError extends Error {
  constructor(public body: ErrorResponse) {
    super(body.message || body.error);
  }
}

export async function apiFetch<T>(
  path: string,
  options: RequestInit = {},
  token?: string
): Promise<T> {
  const headers = new Headers(options.headers);
  if (token) headers.set("Authorization", `Bearer ${token}`);
  if (!(options.body instanceof FormData) && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }

  const res = await fetch(`${API_BASE}${path}`, { ...options, headers });

  if (res.status === 204) return undefined as T;
  if (!res.ok) {
    const err = (await res.json()) as ErrorResponse;
    throw new ApiError(err);
  }
  return (await res.json()) as T;
}
```

## End-to-End Flows

### 1. Tutor Flow (Create & Publish Exam)

1. **(Optional) Upload cover/question image:**
   ```ts
   const form = new FormData();
   form.append("file", file); // jpeg/png/webp/gif, max 5 MB
   const image = await apiFetch<ImageResponse>("/images", { method: "POST", body: form }, token);
   ```
2. **Create questions (`Choices` or `TrueFalse`):**
   - `Choices`: ≥ 2 options, ≥ 1 with `correct: true`.
   - `TrueFalse`: **exactly 2 options** labeled `"True"` and `"False"`, **exactly 1** with `correct: true`.
   ```ts
   const q = await apiFetch<QuestionResponse>("/questions", {
     method: "POST",
     body: JSON.stringify({
       type: "TrueFalse",
       body: "Java records are implicitly final.",
       points: 2,
       imageId: image.id, // optional
       options: [
         { body: "True", correct: true },
         { body: "False", correct: false },
       ],
     }),
   }, token);
   ```
3. **Create exam** (use `durationSeconds`, e.g., `1800` for 30 minutes):
   ```ts
   const exam = await apiFetch<ExamResponse>("/exams", {
     method: "POST",
     body: JSON.stringify({
       title: "Midterm Exam",
       description: "Chapters 1-3",
       startDate: "2027-01-10T08:00:00Z",
       endDate: "2027-01-10T20:00:00Z",
       durationSeconds: 1800,
       retriable: true,
     }),
   }, token);
   ```
4. **Attach & order questions:**
   ```ts
   await apiFetch<ExamQuestionResponse[]>(`/exams/${exam.id}/questions`, {
     method: "PUT",
     body: JSON.stringify({
       questions: [{ questionId: q.id, position: 0 }],
     }),
   }, token);
   ```
5. **Publish exam** to generate `shareCode`:
   ```ts
   const published = await apiFetch<ExamResponse>(`/exams/${exam.id}/publish`, {
     method: "POST",
   }, token);
   // Share published.shareCode with students
   ```
6. **View leaderboard:**
   ```ts
   const lb = await apiFetch<PageResponse<LeaderBoardEntryResponse>>(
     `/exams/${exam.id}/leaderboard?page=0&size=20`,
     {},
     token
   );
   ```

### 2. Student Flow (Take & Submit Exam)

1. **Resolve exam by share code:**
   `GET /api/v1/exams/share/{shareCode}`
2. **Load ordered questions** (keep `includeAnswers=false` so answers are hidden):
   `GET /api/v1/exams/{examId}/questions?includeAnswers=false`
3. **Start (or resume) attempt:**
   `POST /api/v1/exams/{examId}/attempts` with `{ "studentId": "<uuid>" }`
4. **Save answers** as the student navigates (use `optionId: null` to explicitly skip):
   `PUT /api/v1/attempts/{attemptId}/answers?studentId=<uuid>` with `{ "questionId": "<uuid>", "optionId": "<uuid|null>" }`
5. **Submit & grade:**
   `POST /api/v1/attempts/{attemptId}/submit?studentId=<uuid>`
   Returns the graded `AttemptResponse` (`status: "GRADED"`, final `score`, `submittedAt`) and automatically updates the leaderboard.

## WebSocket (STOMP) Reference

The broker is configured at `/ws` for upcoming live-session features:
- **Endpoint:** `ws://localhost:8080/ws` (or `wss://...` in prod)
- **Connect headers:**
  - Teacher: `Authorization: Bearer <JWT_TOKEN>` (or `X-API-Key: <API_KEY>`)
  - Student: `join_code: <SHARE_CODE>`
- **Prefixes:**
  - Subscribe broadcasts: `/topic/...`
  - Subscribe personal feedback: `/user/queue/...`
  - Send client messages: `/app/...`

## Important Notes for Frontend Devs

- **Timer:** Always compute the countdown from `attempt.startedAt + exam.durationSeconds` so refreshing the page preserves the exact remaining time.
- **File uploads:** Never set `Content-Type` manually on `FormData` requests; let the browser add the multipart boundary.
- **API keys:** Raw keys (`rawKey`) from `POST /api/v1/api-keys` are shown **only once** — prompt users to copy immediately.
- **Service deep-dives:** See [README.md](README.md) for detailed docs on every backend service.

---

## Upcoming Sections (Append Here)

- **Automatic `studentId` from JWT:** Derive `studentId` on attempt endpoints from the authenticated student principal instead of query/body params.
- **Live Session WebSocket Events:** Exact `/app/...` payloads and `/topic/...` / `/user/queue/...` event schemas.
- **Written Questions Grading:** Manual grading and feedback endpoints.

---

## Changelog

### v1.3.0 — 2026-12-31
- **Added:** `POST /api/v1/auth/login` now accepts either `email` or `username` along with `password`.

### v1.2.0 — 2026-12-31
- **Added:** Tutor-managed student creation & listing (`POST /api/v1/students`, `GET /api/v1/students`, requires `ROLE_TEACHER` or `ROLE_TUTOR`, supports JWT and `X-API-Key`). Public self-signup as `STUDENT` via `POST /api/v1/auth/register` remains enabled (`createdById: null`).

### v1.1.0 — 2026-12-30
- **Added:** Sign up (`POST /api/v1/auth/register`), Login (`POST /api/v1/auth/login`), and Current User (`GET /api/v1/auth/me`) documentation with TypeScript types and examples.

### v1.0.0 — 2026-12-30
- Added initial REST integration guide for API Keys, Images (Cloudinary/local fallback), Exams, Questions (`Choices`, `TrueFalse`), Attempts, Grading, and Leaderboard.
- Added TypeScript DTO interfaces, `apiFetch` helper, error format, CORS details, and STOMP WebSocket connection reference.
- Standardized exam timer duration on `durationSeconds`.

<!-- Append new versions below using:
### vX.Y.Z — YYYY-MM-DD
- **Added:** ...
- **Changed:** ...
- **Breaking:** ...
-->
