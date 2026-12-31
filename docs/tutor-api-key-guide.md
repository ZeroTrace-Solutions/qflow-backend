# Tutor Guide: Using API Keys (`X-API-Key`)

This guide walks tutors (and tutor-owned AI agents / scripts) through creating an API key and using it to manage exams, create questions, and inspect exam results and leaderboards.

**Base URL:** `https://api-qflow.ztsolutions.tech/api/v1`

---

## 1. Create an API Key

API key management itself requires your tutor JWT (`Authorization: Bearer <JWT_TOKEN>`).

### 1.1 Log in as a Tutor (or register)

```bash
curl -X POST https://api-qflow.ztsolutions.tech/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "ada@ztsolutions.tech",
    "password": "StrongPassword123!"
  }'
```

Copy `accessToken` from the response.

### 1.2 Generate a New API Key

```bash
curl -X POST https://api-qflow.ztsolutions.tech/api/v1/api-keys \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "My Exam Automation Agent",
    "expiresAt": "2027-12-31T23:59:59Z",
    "roles": ["TEACHER"]
  }'
```

- `expiresAt` is optional (must be in the future if provided).
- `roles` is optional (defaults to your tutor roles).

Response (`201 Created`):

```json
{
  "apiKey": {
    "id": "b1a7e2c0-7c4d-4e92-9f4e-6d92f2d4b001",
    "name": "My Exam Automation Agent",
    "keyPrefix": "qf_AbCdEfGh1",
    "roles": "ROLE_TEACHER",
    "active": true,
    "expiresAt": "2027-12-31T23:59:59Z",
    "lastUsedAt": null,
    "createdAt": "2026-12-30T20:00:00Z"
  },
  "rawKey": "qf_AbCdEfGh1234567890..."
}
```

> [!IMPORTANT]
> Save `rawKey` immediately — it is **never stored or returned again**. Only its HMAC-SHA256 hash and prefix are kept in the database.

### 1.3 List or Revoke API Keys

```bash
# List your keys (masked/prefix only)
curl https://api-qflow.ztsolutions.tech/api/v1/api-keys \
  -H "Authorization: Bearer <JWT_TOKEN>"

# Revoke a key immediately
curl -X DELETE https://api-qflow.ztsolutions.tech/api/v1/api-keys/<API_KEY_ID> \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

---

## 2. Authenticating Requests with `X-API-Key`

Pass the raw key in the `X-API-Key` header on every call:

```text
X-API-Key: qf_AbCdEfGh1234567890...
```

Every action executed with this key runs on behalf of the owning tutor (so exam ownership checks apply automatically).

---

## 3. Create Questions

### 3.1 Multiple-Choice Question (`Choices`)

Rules: at least **2 options**, at least **1** with `"correct": true`.

```bash
curl -X POST https://api-qflow.ztsolutions.tech/api/v1/questions \
  -H "X-API-Key: <RAW_API_KEY>" \
  -H "Content-Type: application/json" \
  -d '{
    "type": "Choices",
    "body": "Which keyword prevents a Java class from being subclassed?",
    "points": 2,
    "options": [
      { "body": "static", "correct": false },
      { "body": "final", "correct": true },
      { "body": "abstract", "correct": false }
    ]
  }'
```

### 3.2 True / False Question (`TrueFalse`)

Rules: **exact** 2 options labeled `"True"` and `"False"` (case-insensitive), **exact** 1 with `"correct": true`.

```bash
curl -X POST https://api-qflow.ztsolutions.tech/api/v1/questions \
  -H "X-API-Key: <RAW_API_KEY>" \
  -H "Content-Type: application/json" \
  -d '{
    "type": "TrueFalse",
    "body": "Java records are implicitly final.",
    "points": 1,
    "options": [
      { "body": "True", "correct": true },
      { "body": "False", "correct": false }
    ]
  }'
```

*(Optional)* Attach an image by uploading first via `POST /api/v1/images` (`multipart/form-data`, field `file`, max 5 MB, JPEG/PNG/WebP/GIF) and passing `"imageId": "<IMAGE_ID>"` on the question, option, or exam.

### 3.3 List / View / Delete Questions

```bash
# List active questions (paginated)
curl "https://api-qflow.ztsolutions.tech/api/v1/questions?page=0&size=20" \
  -H "X-API-Key: <RAW_API_KEY>"

# Get a question with its options
curl https://api-qflow.ztsolutions.tech/api/v1/questions/<QUESTION_ID> \
  -H "X-API-Key: <RAW_API_KEY>"

# Soft-delete a question
curl -X DELETE https://api-qflow.ztsolutions.tech/api/v1/questions/<QUESTION_ID> \
  -H "X-API-Key: <RAW_API_KEY>"
```

---

## 4. Create, Attach Questions, and Publish an Exam

### 4.1 Create the Exam

Use `durationSeconds` for the timer (e.g., `1800` = 30 minutes). `durationMins` is automatically derived for backward compatibility.

```bash
curl -X POST https://api-qflow.ztsolutions.tech/api/v1/exams \
  -H "X-API-Key: <RAW_API_KEY>" \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Java Fundamentals Midterm",
    "description": "Covers OOP, Records, and Collections",
    "startDate": "2027-01-10T08:00:00Z",
    "endDate": "2027-01-10T20:00:00Z",
    "durationSeconds": 1800,
    "retriable": true
  }'
```

### 4.2 Attach & Order Questions

```bash
curl -X PUT https://api-qflow.ztsolutions.tech/api/v1/exams/<EXAM_ID>/questions \
  -H "X-API-Key: <RAW_API_KEY>" \
  -H "Content-Type: application/json" \
  -d '{
    "questions": [
      { "questionId": "<QUESTION_1_ID>", "position": 0 },
      { "questionId": "<QUESTION_2_ID>", "position": 1 }
    ]
  }'
```

To inspect your exam questions **with** correct answers:

```bash
curl "https://api-qflow.ztsolutions.tech/api/v1/exams/<EXAM_ID>/questions?includeAnswers=true" \
  -H "X-API-Key: <RAW_API_KEY>"
```

### 4.3 Publish the Exam (Generate Share Code)

```bash
curl -X POST https://api-qflow.ztsolutions.tech/api/v1/exams/<EXAM_ID>/publish \
  -H "X-API-Key: <RAW_API_KEY>"
```

Share the returned `shareCode` (8 uppercase characters) with your students.

### 4.4 List / Update / Delete Your Exams

```bash
# List your exams (paginated)
curl "https://api-qflow.ztsolutions.tech/api/v1/exams?page=0&size=20" \
  -H "X-API-Key: <RAW_API_KEY>"

# Update an exam
curl -X PUT https://api-qflow.ztsolutions.tech/api/v1/exams/<EXAM_ID> \
  -H "X-API-Key: <RAW_API_KEY>" \
  -H "Content-Type: application/json" \
  -d '{ "durationSeconds": 2400, "retriable": false }'

# Delete an exam
curl -X DELETE https://api-qflow.ztsolutions.tech/api/v1/exams/<EXAM_ID> \
  -H "X-API-Key: <RAW_API_KEY>"
```

---

## 5. Create & List Students (Tutor-Managed)

You can create student accounts on behalf of your students using your `X-API-Key` (or tutor JWT).  
- `email` is **optional** for students.
- Students can log in using their `username` (or `email` if provided) via `POST https://api-qflow.ztsolutions.tech/api/v1/auth/login`.
- Public student self-signup (`POST /api/v1/auth/register` with `"role": "STUDENT"`) also remains available.

### 5.1 Create a Student

```bash
curl -X POST https://api-qflow.ztsolutions.tech/api/v1/students \
  -H "X-API-Key: <RAW_API_KEY>" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "stu_grace",
    "password": "StrongPassword123!",
    "name": "Grace Hopper"
  }'
```

Response (`201 Created`):

```json
{
  "id": "f10e8b22-3344-4d55-9a66-7b88c99d0011",
  "username": "stu_grace",
  "email": null,
  "name": "Grace Hopper",
  "dob": null,
  "createdById": "c7a1f3d0-2211-4b55-9a88-112233445566",
  "createdAt": "2026-12-31T06:00:00Z"
}
```

### 5.2 List Students You Created

```bash
curl "https://api-qflow.ztsolutions.tech/api/v1/students?page=0&size=20" \
  -H "X-API-Key: <RAW_API_KEY>"
```

---

## 6. Get Exam Results & Leaderboard

### 6.1 Ranked Leaderboard

Ordered by highest `score` first, then fastest `timeTakenMins`, then earliest completion:

```bash
curl "https://api-qflow.ztsolutions.tech/api/v1/exams/<EXAM_ID>/leaderboard?page=0&size=20" \
  -H "X-API-Key: <RAW_API_KEY>"
```

Response (`200 OK`):

```json
{
  "content": [
    {
      "examId": "d21a9c00-1122-4a33-8b44-5c66d77e8899",
      "studentId": "f10e8b22-3344-4d55-9a66-7b88c99d0011",
      "studentName": "Grace Hopper",
      "bestAttemptId": "a49d2f18-92f1-4c23-9e2a-9f1a6f33b201",
      "score": 3,
      "timeTakenMins": 4,
      "loggedIn": "2027-01-10T08:05:00Z",
      "finishedIn": "2027-01-10T08:09:12Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

### 6.2 Individual Student Attempts / Results

To view all attempts (including retries and final scores) for a specific student on an exam:

```bash
curl "https://api-qflow.ztsolutions.tech/api/v1/exams/<EXAM_ID>/attempts?studentId=<STUDENT_ID>" \
  -H "X-API-Key: <RAW_API_KEY>"
```

Response (`200 OK`):

```json
[
  {
    "id": "a49d2f18-92f1-4c23-9e2a-9f1a6f33b201",
    "examId": "d21a9c00-1122-4a33-8b44-5c66d77e8899",
    "studentId": "f10e8b22-3344-4d55-9a66-7b88c99d0011",
    "attemptNumber": 1,
    "status": "GRADED",
    "score": 3,
    "startedAt": "2027-01-10T08:05:00Z",
    "submittedAt": "2027-01-10T08:09:12Z"
  }
]
```

> [!TIP]
> You can grab `studentId` directly from any leaderboard entry to inspect that student's attempt history.

---

## 7. Common Errors

| Status | Cause |
| --- | --- |
| `400 Bad Request` | Invalid payload (e.g., `TrueFalse` options not exactly `True`/`False`, missing title, `endDate < startDate`, `durationSeconds < 1`) |
| `401 Unauthorized` | Missing, invalid, revoked, or expired `X-API-Key` |
| `403 Forbidden` | Attempting to modify/publish/delete an exam owned by another tutor |
| `404 Not Found` | Exam, question, image, or share code does not exist |
| `413 Content Too Large` | Uploaded image exceeds 5 MB |

## 8. Security Best Practices

- Never commit `rawKey` to git or expose it in frontend browser code — keep it in server-side/agent env vars.
- Set `expiresAt` on temporary keys and revoke unused keys with `DELETE /api/v1/api-keys/{id}`.
- Give each agent/script its own named key so you can audit `lastUsedAt` and revoke individually.
