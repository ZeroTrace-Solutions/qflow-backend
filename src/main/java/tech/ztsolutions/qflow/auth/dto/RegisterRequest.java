package tech.ztsolutions.qflow.auth.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank(message = "Username is required")
		@Size(min = 3, max = 100, message = "Username must be between 3 and 100 characters")
		String username,

		@NotBlank(message = "Email is required")
		@Email(message = "Email must be valid")
		@Size(max = 255)
		String email,

		@NotBlank(message = "Password is required")
		@Size(min = 8, max = 100, message = "Password must be at least 8 characters")
		String password,

		@NotBlank(message = "Full name is required")
		@Size(max = 255)
		String name,

		LocalDate dob,

		@NotNull(message = "Role is required (TUTOR or STUDENT)")
		AccountRole role
) {

	public enum AccountRole {
		TUTOR,
		STUDENT
	}
}
