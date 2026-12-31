package tech.ztsolutions.qflow.student.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import tech.ztsolutions.qflow.domain.entity.Student;

public record StudentResponse(
		UUID id,
		String username,
		String email,
		String name,
		LocalDate dob,
		UUID createdById,
		Instant createdAt
) {

	public static StudentResponse from(Student student) {
		return new StudentResponse(
				student.getUserId(),
				student.getUser().getUsername(),
				student.getUser().getEmail(),
				student.getName(),
				student.getDob(),
				student.getCreatedBy() != null ? student.getCreatedBy().getUserId() : null,
				student.getUser().getCreatedAt()
		);
	}
}
