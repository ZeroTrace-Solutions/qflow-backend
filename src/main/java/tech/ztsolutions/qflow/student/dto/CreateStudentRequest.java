package tech.ztsolutions.qflow.student.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateStudentRequest(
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

		LocalDate dob
) {
}
