package tech.ztsolutions.qflow.security;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.ztsolutions.qflow.config.AppProperties;

@Slf4j
@Service
public class ApiKeyService {

	private static final String HMAC_ALGORITHM = "HmacSHA256";

	private final ApiKeyRepository apiKeyRepository;
	private final byte[] pepperBytes;

	public ApiKeyService(ApiKeyRepository apiKeyRepository, AppProperties appProperties) {
		this.apiKeyRepository = apiKeyRepository;
		String pepper = appProperties.security().apiKeyPepper();
		if (pepper == null || pepper.isBlank()) {
			throw new IllegalStateException("app.security.api-key-pepper (API_KEY_PEPPER) must be configured");
		}
		this.pepperBytes = pepper.getBytes(StandardCharsets.UTF_8);
	}

	public String hashKey(String rawApiKey) {
		try {
			Mac mac = Mac.getInstance(HMAC_ALGORITHM);
			mac.init(new SecretKeySpec(pepperBytes, HMAC_ALGORITHM));
			byte[] digest = mac.doFinal(rawApiKey.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException | InvalidKeyException ex) {
			throw new IllegalStateException("Failed to initialize HMAC-SHA256 for API key hashing", ex);
		}
	}

	@Transactional
	public Optional<AuthenticatedTeacher> authenticate(String rawApiKey) {
		if (rawApiKey == null || rawApiKey.isBlank()) {
			return Optional.empty();
		}

		Instant now = Instant.now();
		String keyHash = hashKey(rawApiKey.trim());

		return apiKeyRepository.findActiveByKeyHash(keyHash, now)
				.map(apiKey -> {
					apiKey.setLastUsedAt(now);
					List<String> roles = Arrays.stream(apiKey.getRoles().split(","))
							.map(String::trim)
							.filter(r -> !r.isEmpty())
							.toList();
					if (roles.isEmpty()) {
						roles = List.of("ROLE_TEACHER");
					}
					return new AuthenticatedTeacher(
							apiKey.getOwnerId(),
							apiKey.getOwnerEmail(),
							roles,
							AuthenticatedTeacher.AuthMethod.API_KEY
					);
				});
	}
}
