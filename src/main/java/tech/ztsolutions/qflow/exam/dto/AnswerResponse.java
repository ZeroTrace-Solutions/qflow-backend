package tech.ztsolutions.qflow.exam.dto;

import java.time.Instant;
import java.util.UUID;

import tech.ztsolutions.qflow.domain.entity.Answer;

public record AnswerResponse(
		UUID id,
		UUID attemptId,
		UUID questionId,
		UUID optionId,
		int score,
		Instant createdAt
) {

	public static AnswerResponse from(Answer answer) {
		return new AnswerResponse(
				answer.getId(),
				answer.getAttempt().getId(),
				answer.getQuestion().getId(),
				answer.getOption() != null ? answer.getOption().getId() : null,
				answer.getScore(),
				answer.getCreatedAt()
		);
	}
}
