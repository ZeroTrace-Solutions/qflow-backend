package tech.ztsolutions.qflow.auth.dto;

public record AuthResponse(
		String accessToken,
		String tokenType,
		long expiresInSeconds,
		AuthUserResponse user
) {

	public static AuthResponse bearer(String accessToken, long expiresInSeconds, AuthUserResponse user) {
		return new AuthResponse(accessToken, "Bearer", expiresInSeconds, user);
	}
}
