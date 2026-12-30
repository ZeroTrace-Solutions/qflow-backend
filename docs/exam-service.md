# Exam Service

Manages exam creation, scheduling, publishing (unique share codes), ownership enforcement, and attaching/ordering questions on an exam.

## Business Logic

- Every exam is owned by a `Tutor` (`created_by`). Only the owning tutor may update, publish, delete, or modify the question list of an exam.
- Scheduling supports optional `startDate` and `endDate` (`endDate` must not precede `startDate`).
- Timer precision uses **`durationSeconds`** (`exams.duration_seconds`, added in `V4`). Whenever `durationSeconds` is set, `durationMins` is automatically synchronized as `ceil(durationSeconds / 60.0)` for backward compatibility.
- Publishing generates a unique 8-character uppercase share code (excluding visually ambiguous characters like `0`, `O`, `1`, `I`). Calling publish again on an already published exam keeps the existing share code.
- `is_retriable` controls whether students may start additional attempts after completing one.
- Questions are attached with explicit `position` values and returned sorted ascending. Student-facing queries omit `correct` and `point` fields unless `includeAnswers=true`.

## Service Logic

- **Class:** `tech.ztsolutions.qflow.exam.ExamService`
- **Key Methods:**
  - `createExam(UUID tutorId, CreateExamRequest request)` — Validates tutor existence, schedule, optional `imageId`, syncs duration, and saves `Exam`.
  - `getExam(UUID examId)` / `getExamByShareCode(String shareCode)` — Fetches exam metadata.
  - `listExamsByTutor(UUID tutorId, Pageable pageable)` — Returns paginated exams owned by the tutor (`created_at DESC`).
  - `updateExam(UUID tutorId, UUID examId, UpdateExamRequest request)` — Enforces ownership, validates merged schedule, updates provided fields.
  - `publishExam(UUID tutorId, UUID examId)` — Enforces ownership and generates a unique share code if not already present.
  - `deleteExam(UUID tutorId, UUID examId)` — Enforces ownership and deletes the exam.
  - `attachQuestions(UUID tutorId, UUID examId, AttachQuestionsRequest request)` — Enforces ownership, verifies questions exist (and are not soft-deleted), upserts `ExamQuestion` links with positions.
  - `detachQuestion(UUID tutorId, UUID examId, UUID questionId)` — Enforces ownership and deletes the link.
  - `getExamQuestions(UUID examId, boolean includeAnswers)` — Returns ordered `ExamQuestionResponse` items with options.

## Tables and Repositories

- **Migrations:** `V3__create_core_schema.sql`, `V4__add_duration_seconds_to_exams.sql`
- **Tables:**
  - `exams` (`id`, `title`, `description`, `share_code`, `image_id`, `start_date`, `end_date`, `duration_mins`, `duration_seconds`, `is_retriable`, `created_by`, `created_at`, `updated_at`)
  - `exam_questions` (`exam_id`, `question_id`, `position`; composite PK `(exam_id, question_id)`)
  - `tutors` (`user_id`, `name`, `dob`)
- **Entities:** `Exam`, `ExamQuestion`, `ExamQuestionId`, `Tutor`, `Image`
- **Repositories:**
  - `ExamRepository`: `findAllByCreatedByUserIdOrderByCreatedAtDesc`, `findByShareCode`, `existsByShareCode`
  - `ExamQuestionRepository`: `findAllByExamIdOrderByPositionAsc`, `deleteByExamIdAndQuestionId`
  - `TutorRepository`

## Controller and Endpoints

- **Controller:** `tech.ztsolutions.qflow.exam.ExamController`
- **Base Path:** `/api/v1/exams` (supports JWT Bearer and `X-API-Key`)

| Method | Path | Description | Status |
| --- | --- | --- | --- |
| `POST` | `/api/v1/exams` | Create a new exam | `201 Created` |
| `GET` | `/api/v1/exams` | List caller's exams (paginated) | `200 OK` |
| `GET` | `/api/v1/exams/{examId}` | Get exam by ID | `200 OK` |
| `GET` | `/api/v1/exams/share/{shareCode}` | Get exam by share code | `200 OK` |
| `PUT` | `/api/v1/exams/{examId}` | Update an owned exam | `200 OK` |
| `POST` | `/api/v1/exams/{examId}/publish` | Publish exam and generate share code | `200 OK` |
| `DELETE` | `/api/v1/exams/{examId}` | Delete an owned exam | `204 No Content` |
| `PUT` | `/api/v1/exams/{examId}/questions` | Attach or reorder questions | `200 OK` |
| `GET` | `/api/v1/exams/{examId}/questions?includeAnswers=false` | List ordered exam questions | `200 OK` |
| `DELETE` | `/api/v1/exams/{examId}/questions/{questionId}` | Detach a question | `204 No Content` |
| `GET` | `/api/v1/exams/{examId}/leaderboard` | Paginated ranked leaderboard | `200 OK` |

## Expected Errors

| HTTP Status | Trigger |
| --- | --- |
| `400 Bad Request` | Missing `title`, `durationSeconds < 1`, or `endDate < startDate` |
| `401 Unauthorized` | Unauthenticated request |
| `403 Forbidden` | Modifying/publishing/deleting an exam owned by another tutor |
| `404 Not Found` | Exam, tutor, share code, question, or image not found |

## Example Usage

### Create Exam

```bash
curl -X POST http://localhost:8080/api/v1/exams \
  -H "X-API-Key: <API_KEY>" \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Java Fundamentals Midterm",
    "description": "Covers OOP, Collections, and Streams",
    "startDate": "2027-01-10T08:00:00Z",
    "endDate": "2027-01-10T20:00:00Z",
    "durationSeconds": 1800,
    "retriable": true
  }'
```

### Publish Exam

```bash
curl -X POST http://localhost:8080/api/v1/exams/<EXAM_ID>/publish \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

### Attach and Order Questions

```bash
curl -X PUT http://localhost:8080/api/v1/exams/<EXAM_ID>/questions \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "questions": [
      { "questionId": "<Q1_ID>", "position": 0 },
      { "questionId": "<Q2_ID>", "position": 1 }
    ]
  }'
```
