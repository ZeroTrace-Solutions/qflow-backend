package tech.ztsolutions.qflow.exam.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record SaveAnswerRequest(
		@NotNull(message = "questionId is required")
		UUID questionId,
		UUID optionId
) {
}
