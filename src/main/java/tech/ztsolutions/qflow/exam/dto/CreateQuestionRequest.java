package tech.ztsolutions.qflow.exam.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tech.ztsolutions.qflow.domain.enums.QuestionType;

public record CreateQuestionRequest(
		@NotNull(message = "Question type is required")
		QuestionType type,
		@NotBlank(message = "Question body is required")
		String body,
		UUID imageId,
		@Min(value = 1, message = "points must be at least 1")
		Integer points,
		@Valid
		List<CreateOptionRequest> options
) {
}
