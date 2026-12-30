package tech.ztsolutions.qflow.exam.dto;

import java.time.Instant;
import java.util.UUID;

import tech.ztsolutions.qflow.domain.entity.ExamAttempt;
import tech.ztsolutions.qflow.domain.enums.AttemptStatus;

public record AttemptResponse(
		UUID id,
		UUID examId,
		UUID studentId,
		int attemptNumber,
		AttemptStatus status,
		int score,
		Instant startedAt,
		Instant submittedAt
) {

	public static AttemptResponse from(ExamAttempt attempt) {
		return new AttemptResponse(
				attempt.getId(),
				attempt.getExam().getId(),
				attempt.getStudent().getUserId(),
				attempt.getAttemptNumber(),
				attempt.getStatus(),
				attempt.getScore(),
				attempt.getStartedAt(),
				attempt.getSubmittedAt()
		);
	}
}
