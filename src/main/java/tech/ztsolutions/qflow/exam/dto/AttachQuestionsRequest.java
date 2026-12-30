package tech.ztsolutions.qflow.exam.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

public record AttachQuestionsRequest(
		@NotEmpty(message = "At least one question is required")
		@Valid
		List<ExamQuestionItemRequest> questions
) {
}
