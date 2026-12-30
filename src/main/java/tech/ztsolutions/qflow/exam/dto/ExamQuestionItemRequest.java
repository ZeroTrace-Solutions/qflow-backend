package tech.ztsolutions.qflow.exam.dto;

import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ExamQuestionItemRequest(
		@NotNull(message = "questionId is required")
		UUID questionId,
		@Min(value = 0, message = "position must be >= 0")
		int position
) {
}
