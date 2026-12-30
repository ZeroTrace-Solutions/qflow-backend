package tech.ztsolutions.qflow.exam.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record StartAttemptRequest(
		@NotNull(message = "studentId is required")
		UUID studentId
) {
}
