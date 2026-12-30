# Exam Attempt Service

Manages the student exam attempt lifecycle (start/resume, retry enforcement, schedule & timer checks), answer recording, automatic grading for `Choices`/`TrueFalse`, and leaderboard upsert/ranking.

## Business Logic

- **Exam window:** Starting an attempt fails if `now < startDate` or `now > endDate`.
- **Resume:** If the student already has an `IN_PROGRESS` attempt for the exam, that attempt is returned instead of creating a duplicate.
- **Retries:** If prior attempts exist and `exam.is_retriable == false`, starting a new attempt is rejected (`409 Conflict`). When `is_retriable == true`, `attempt_number` increments automatically.
- **Timer:** Saving an answer checks `startedAt + durationSeconds` when `durationSeconds` is set.
- **Answers:** Students may update their answer while the attempt is `IN_PROGRESS`. Passing `optionId: null` records a skipped answer (distinct from a wrong answer). Each `(attempt_id, question_id)` pair is unique.
- **Grading:** On submit, each saved answer is scored:
  - Selected option is `null` or `is_correct == false` → `0`.
  - Selected option is correct → `option.point > 0 ? option.point : question.points`.
  - Attempt status transitions to `GRADED` with `submitted_at = now`.
- **Leaderboard upsert:** One row per `(exam_id, student_id)`. Updated only when no row exists yet, when the new score is strictly higher, or on a tie with strictly lower `time_taken_mins`. Ranked by `score DESC`, `time_taken_mins ASC`, `created_at ASC`.

## Service Logic

- **Class:** `tech.ztsolutions.qflow.exam.ExamAttemptService`
- **Key Methods:**
  - `startAttempt(UUID examId, UUID studentId)` — Validates exam/student, schedule window, resume/retry rules, creates `ExamAttempt`.
  - `saveAnswer(UUID attemptId, UUID studentId, SaveAnswerRequest request)` — Validates ownership, `IN_PROGRESS`, duration deadline, question membership on exam, option membership on question; upserts `Answer`.
  - `submitAttempt(UUID attemptId, UUID studentId)` — Validates ownership & `IN_PROGRESS`, scores all saved answers, updates `ExamAttempt` to `GRADED`, and upserts `LeaderBoard`.
  - `getStudentAttempts(UUID examId, UUID studentId)` — Lists attempts ordered by `attempt_number DESC`.
  - `getLeaderBoard(UUID examId, Pageable pageable)` — Returns ranked `PageResponse<LeaderBoardEntryResponse>`.

## Tables and Repositories

- **Migration:** `V3__create_core_schema.sql`
- **Tables:**
  - `exam_attempts` (`id`, `exam_id`, `student_id`, `attempt_number`, `status`, `score`, `started_at`, `submitted_at`; unique `(exam_id, student_id, attempt_number)`)
  - `answers` (`id`, `attempt_id`, `student_id`, `question_id`, `option_id`, `score`, `created_at`; unique `(attempt_id, question_id)`)
  - `leader_boards` (`exam_id`, `student_id`, `best_attempt_id`, `score`, `time_taken_mins`, `logged_in`, `finished_in`, `created_at`; composite PK `(exam_id, student_id)`)
- **Entities:** `ExamAttempt`, `Answer`, `LeaderBoard`, `LeaderBoardId`, `Student`
- **Enums:** `AttemptStatus` (`IN_PROGRESS`, `SUBMITTED`, `GRADED`)
- **Repositories:**
  - `ExamAttemptRepository`: `findAllByExamIdAndStudentUserIdOrderByAttemptNumberDesc`, `findByExamIdAndStudentUserIdAndStatus`, `countByExamIdAndStudentUserId`
  - `AnswerRepository`: `findAllByAttemptId`, `findByAttemptIdAndQuestionId`
  - `LeaderBoardRepository`: `findAllByExamIdOrderByScoreDescTimeTakenMinsAscCreatedAtAsc`
  - `StudentRepository`

## Controller and Endpoints

- **Controller:** `tech.ztsolutions.qflow.exam.ExamAttemptController` (plus leaderboard read on `ExamController`)

| Method | Path | Description | Status |
| --- | --- | --- | --- |
| `POST` | `/api/v1/exams/{examId}/attempts` | Start or resume an attempt | `201 Created` |
| `GET` | `/api/v1/exams/{examId}/attempts?studentId=...` | List student attempts for an exam | `200 OK` |
| `PUT` | `/api/v1/attempts/{attemptId}/answers?studentId=...` | Save or update an answer | `200 OK` |
| `POST` | `/api/v1/attempts/{attemptId}/submit?studentId=...` | Submit, grade, and update leaderboard | `200 OK` |
| `GET` | `/api/v1/exams/{examId}/leaderboard` | View ranked leaderboard | `200 OK` |

## Expected Errors

| HTTP Status | Trigger |
| --- | --- |
| `400 Bad Request` | Question does not belong to exam, or option does not belong to question |
| `401 Unauthorized` | Unauthenticated request |
| `403 Forbidden` | Saving or submitting an attempt owned by another student |
| `404 Not Found` | Exam, student, attempt, question, or option not found |
| `409 Conflict` | Exam not started / already ended, retry disallowed, attempt already submitted/graded, or duration expired |

## Example Usage

### Start Attempt

```bash
curl -X POST http://localhost:8080/api/v1/exams/<EXAM_ID>/attempts \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{ "studentId": "<STUDENT_ID>" }'
```

### Save Answer

```bash
curl -X PUT "http://localhost:8080/api/v1/attempts/<ATTEMPT_ID>/answers?studentId=<STUDENT_ID>" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "questionId": "<QUESTION_ID>",
    "optionId": "<OPTION_ID>"
  }'
```

### Submit & Grade Attempt

```bash
curl -X POST "http://localhost:8080/api/v1/attempts/<ATTEMPT_ID>/submit?studentId=<STUDENT_ID>" \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

Response (`200 OK`):

```json
{
  "id": "a49d2f18-92f1-4c23-9e2a-9f1a6f33b201",
  "examId": "d21a9c00-1122-4a33-8b44-5c66d77e8899",
  "studentId": "f10e8b22-3344-4d55-9a66-7b88c99d0011",
  "attemptNumber": 1,
  "status": "GRADED",
  "score": 5,
  "startedAt": "2026-12-30T05:00:00Z",
  "submittedAt": "2026-12-30T05:02:00Z"
}
```
