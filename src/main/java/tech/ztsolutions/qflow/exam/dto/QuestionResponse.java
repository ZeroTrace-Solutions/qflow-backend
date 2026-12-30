package tech.ztsolutions.qflow.exam.dto;

import java.util.List;
import java.util.UUID;

import tech.ztsolutions.qflow.domain.entity.Question;
import tech.ztsolutions.qflow.domain.enums.QuestionType;

public record QuestionResponse(
		UUID id,
		QuestionType type,
		String body,
		UUID imageId,
		String imageUrl,
		int points,
		List<OptionResponse> options
) {

	public static QuestionResponse from(Question question, List<OptionResponse> options) {
		return new QuestionResponse(
				question.getId(),
				question.getType(),
				question.getBody(),
				question.getImage() != null ? question.getImage().getId() : null,
				question.getImage() != null ? question.getImage().getImageUrl() : null,
				question.getPoints(),
				options
		);
	}
}
