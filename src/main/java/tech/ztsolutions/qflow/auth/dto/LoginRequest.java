package tech.ztsolutions.qflow.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
		String email,
		String username,

		@NotBlank(message = "Password is required")
		String password
) {
}
