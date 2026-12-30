package tech.ztsolutions.qflow.security.dto;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateApiKeyRequest(
		@NotBlank(message = "API key name is required")
		@Size(max = 100, message = "Name must be at most 100 characters")
		String name,
		Instant expiresAt,
		List<String> roles
) {
}
