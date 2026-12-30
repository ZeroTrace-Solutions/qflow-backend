package tech.ztsolutions.qflow.exam.dto;

import java.util.UUID;

import tech.ztsolutions.qflow.domain.entity.Option;

public record OptionResponse(
		UUID id,
		String body,
		boolean correct,
		int point,
		UUID imageId,
		String imageUrl
) {

	public static OptionResponse from(Option option, boolean includeAnswer) {
		return new OptionResponse(
				option.getId(),
				option.getBody(),
				includeAnswer && option.isCorrect(),
				includeAnswer ? option.getPoint() : 0,
				option.getImage() != null ? option.getImage().getId() : null,
				option.getImage() != null ? option.getImage().getImageUrl() : null
		);
	}
}
