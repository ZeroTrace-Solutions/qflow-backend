package tech.ztsolutions.qflow.exam.dto;

import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record CreateOptionRequest(
		@NotBlank(message = "Option body is required")
		String body,
		boolean correct,
		@Min(value = 0, message = "point must be >= 0")
		Integer point,
		UUID imageId
) {
}
