# QFlow Backend — Service Documentation

Per-service reference documentation covering business logic, service internals, database tables and repositories, REST controllers/endpoints, expected errors, and example usage.

## Guides

- [Frontend Integration Guide](frontend-guide.md) — Base URLs, auth, CORS, TypeScript types, fetch helper, tutor/student flows, and WebSocket STOMP reference
- [Tutor API Key Guide](tutor-api-key-guide.md) — Create/use `X-API-Key` to create questions, build/publish exams, and fetch results & leaderboards

## Services

- [Auth Service](auth-service.md) — `AuthService` (`/api/v1/auth`: register, login, me)
- [API Key Service](api-key-service.md) — `ApiKeyService` (`/api/v1/api-keys`)
- [Image Service](image-service.md) — `ImageService` (`/api/v1/images`)
- [Exam Service](exam-service.md) — `ExamService` (`/api/v1/exams`)
- [Question Service](question-service.md) — `QuestionService` (`/api/v1/questions`)
- [Exam Attempt Service](exam-attempt-service.md) — `ExamAttemptService` (`/api/v1/exams/{examId}/attempts`, `/api/v1/attempts/{attemptId}/**`)

## Standard Error Format

All errors returned by `GlobalExceptionHandler` and security filters use:

```json
{
  "timestamp": "2026-12-30T05:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/exams",
  "fieldErrors": [
    {
      "field": "title",
      "message": "Exam title is required"
    }
  ]
}
```
