package tech.ztsolutions.qflow.exam.dto;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateExamRequest(
		@NotBlank(message = "Exam title is required")
		@Size(max = 255)
		String title,
		String description,
		UUID imageId,
		Instant startDate,
		Instant endDate,
		@Min(value = 1, message = "durationSeconds must be at least 1")
		Integer durationSeconds,
		Boolean retriable
) {
}
