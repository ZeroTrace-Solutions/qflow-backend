package tech.ztsolutions.qflow.image.dto;

import java.time.Instant;
import java.util.UUID;

import tech.ztsolutions.qflow.domain.entity.Image;

public record ImageResponse(
		UUID id,
		String imageUrl,
		String storageKey,
		Instant createdAt
) {

	public static ImageResponse from(Image image) {
		return new ImageResponse(
				image.getId(),
				image.getImageUrl(),
				image.getStorageKey(),
				image.getCreatedAt()
		);
	}
}
