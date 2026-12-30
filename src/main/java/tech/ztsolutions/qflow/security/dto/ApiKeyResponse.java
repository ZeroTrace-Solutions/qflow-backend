package tech.ztsolutions.qflow.security.dto;

import java.time.Instant;
import java.util.UUID;

import tech.ztsolutions.qflow.security.ApiKey;

public record ApiKeyResponse(
		UUID id,
		String name,
		String keyPrefix,
		String roles,
		boolean active,
		Instant expiresAt,
		Instant lastUsedAt,
		Instant createdAt
) {

	public static ApiKeyResponse from(ApiKey key) {
		return new ApiKeyResponse(
				key.getId(),
				key.getName(),
				key.getKeyPrefix(),
				key.getRoles(),
				key.isActive(),
				key.getExpiresAt(),
				key.getLastUsedAt(),
				key.getCreatedAt()
		);
	}
}
