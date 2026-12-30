# Question Service

Manages reusable questions and their answer options (`Choices`, `TrueFalse`, and schema-ready `Written`), with optional image attachments and soft deletion.

## Business Logic

- **Question types (`QuestionType`):**
  - `Choices`: requires at least **2 options** and at least **1 correct** option.
  - `TrueFalse`: requires **exactly 2 options** labeled `True` and `False` (case-insensitive) and **exactly 1 correct** option, keeping skipped vs. wrong answers unambiguous.
  - `Written`: preserved in the enum and schema for future grading support; options are optional.
- If an option's `point` is omitted, it defaults to `question.points` when `correct = true`, or `0` when `correct = false`.
- Deleting a question sets `deleted_at` (soft delete) so historical exam attempts and answers remain intact.

## Service Logic

- **Class:** `tech.ztsolutions.qflow.exam.QuestionService`
- **Key Methods:**
  - `createQuestion(CreateQuestionRequest request)` — Validates option rules by `QuestionType`, resolves optional `imageId` on the question and options, saves `Question` and `Option` rows.
  - `getQuestion(UUID questionId)` — Fetches a non-deleted question and its options (with answers included).
  - `listQuestions(Pageable pageable)` — Paginated list of non-deleted questions (`created_at DESC`).
  - `deleteQuestion(UUID questionId)` — Soft-deletes the question by setting `deletedAt = Instant.now()`.

## Tables and Repositories

- **Migration:** `V3__create_core_schema.sql`
- **Tables:**
  - `questions` (`id`, `type`, `body`, `image_id`, `points`, `created_at`, `updated_at`, `deleted_at`)
  - `options` (`id`, `question_id`, `body`, `is_correct`, `point`, `image_id`, `created_at`, `updated_at`)
- **Entities:** `Question`, `Option`, `Image`
- **Enums:** `QuestionType` (`Choices`, `TrueFalse`, `Written`)
- **Repositories:**
  - `QuestionRepository`: `findAllByDeletedAtIsNullOrderByCreatedAtDesc`, `findByIdAndDeletedAtIsNull`
  - `OptionRepository`: `findAllByQuestionIdOrderByCreatedAtAsc`, `deleteAllByQuestionId`

## Controller and Endpoints

- **Controller:** `tech.ztsolutions.qflow.exam.QuestionController`
- **Base Path:** `/api/v1/questions` (supports JWT Bearer and `X-API-Key`)

| Method | Path | Description | Status |
| --- | --- | --- | --- |
| `POST` | `/api/v1/questions` | Create a question with options | `201 Created` |
| `GET` | `/api/v1/questions` | List active questions (paginated) | `200 OK` |
| `GET` | `/api/v1/questions/{questionId}` | Get a question and its options | `200 OK` |
| `DELETE` | `/api/v1/questions/{questionId}` | Soft-delete a question | `204 No Content` |

## Expected Errors

| HTTP Status | Trigger |
| --- | --- |
| `400 Bad Request` | Missing `type`/`body`, `points < 1`, < 2 options for `Choices`/`TrueFalse`, no correct option, or `TrueFalse` options not exactly `True`/`False` with 1 correct |
| `401 Unauthorized` | Unauthenticated request |
| `404 Not Found` | Question or referenced `imageId` not found |

## Example Usage

### Create a `Choices` Question

```bash
curl -X POST http://localhost:8080/api/v1/questions \
  -H "X-API-Key: <API_KEY>" \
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

### Create a `TrueFalse` Question

```bash
curl -X POST http://localhost:8080/api/v1/questions \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "type": "TrueFalse",
    "body": "Records in Java are implicitly final.",
    "points": 1,
    "options": [
      { "body": "True", "correct": true },
      { "body": "False", "correct": false }
    ]
  }'
```
