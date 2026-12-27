package tech.ztsolutions.qflow.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.SecretKey;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tech.ztsolutions.qflow.config.AppProperties;

@Slf4j
@Service
public class JwtService {

	private static final String CLAIM_EMAIL = "email";
	private static final String CLAIM_ROLES = "roles";

	private final SecretKey signingKey;

	public JwtService(AppProperties appProperties) {
		String rawSecret = appProperties.security().jwtSecret();
		if (rawSecret == null || rawSecret.isBlank()) {
			throw new IllegalStateException("app.security.jwt-secret (JWT_SECRET) must be configured");
		}
		this.signingKey = Keys.hmacShaKeyFor(decodeSecret(rawSecret));
	}

	public String generateToken(UUID teacherId, String email, List<String> roles, Duration ttl) {
		Instant now = Instant.now();
		return Jwts.builder()
				.subject(teacherId.toString())
				.claim(CLAIM_EMAIL, email)
				.claim(CLAIM_ROLES, roles)
				.issuedAt(Date.from(now))
				.expiration(Date.from(now.plus(ttl)))
				.signWith(signingKey)
				.compact();
	}

	public Optional<AuthenticatedTeacher> parseAndValidate(String token) {
		try {
			Claims claims = Jwts.parser()
					.verifyWith(signingKey)
					.build()
					.parseSignedClaims(token)
					.getPayload();

			UUID id = UUID.fromString(claims.getSubject());
			String email = claims.get(CLAIM_EMAIL, String.class);
			List<String> roles = extractRoles(claims);

			return Optional.of(new AuthenticatedTeacher(
					id,
					email != null ? email : "",
					roles,
					AuthenticatedTeacher.AuthMethod.JWT
			));
		} catch (JwtException | IllegalArgumentException ex) {
			log.debug("Invalid JWT token: {}", ex.getMessage());
			return Optional.empty();
		}
	}

	private List<String> extractRoles(Claims claims) {
		Object raw = claims.get(CLAIM_ROLES);
		if (raw instanceof List<?> list) {
			return list.stream().map(String::valueOf).toList();
		}
		if (raw instanceof String str && !str.isBlank()) {
			return Arrays.stream(str.split(","))
					.map(String::trim)
					.filter(r -> !r.isEmpty())
					.toList();
		}
		return List.of("ROLE_TEACHER");
	}

	private byte[] decodeSecret(String secret) {
		try {
			byte[] decoded = Base64.getDecoder().decode(secret);
			if (decoded.length >= 32) {
				return decoded;
			}
		} catch (IllegalArgumentException ignored) {
			// Fall back to raw UTF-8 bytes
		}
		byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
		if (bytes.length < 32) {
			throw new IllegalStateException("JWT_SECRET must be at least 32 bytes (256 bits)");
		}
		return bytes;
	}
}
