package tech.ztsolutions.qflow.exam.dto;

import java.time.Instant;
import java.util.UUID;

import tech.ztsolutions.qflow.domain.entity.Exam;

public record ExamResponse(
		UUID id,
		String title,
		String description,
		String shareCode,
		UUID imageId,
		String imageUrl,
		Instant startDate,
		Instant endDate,
		Integer durationSeconds,
		Integer durationMins,
		boolean retriable,
		UUID createdById,
		Instant createdAt,
		Instant updatedAt
) {

	public static ExamResponse from(Exam exam) {
		return new ExamResponse(
				exam.getId(),
				exam.getTitle(),
				exam.getDescription(),
				exam.getShareCode(),
				exam.getImage() != null ? exam.getImage().getId() : null,
				exam.getImage() != null ? exam.getImage().getImageUrl() : null,
				exam.getStartDate(),
				exam.getEndDate(),
				exam.getDurationSeconds(),
				exam.getDurationMins(),
				exam.isRetriable(),
				exam.getCreatedBy().getUserId(),
				exam.getCreatedAt(),
				exam.getUpdatedAt()
		);
	}
}
