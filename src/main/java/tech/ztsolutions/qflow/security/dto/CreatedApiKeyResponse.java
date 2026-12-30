package tech.ztsolutions.qflow.security.dto;

/**
 * Returned ONCE upon API key creation. The raw key is never persisted or returned again.
 */
public record CreatedApiKeyResponse(
		ApiKeyResponse apiKey,
		String rawKey
) {
}
