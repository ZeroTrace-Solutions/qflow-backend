package tech.ztsolutions.qflow.security;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.ztsolutions.qflow.config.AppProperties;
import tech.ztsolutions.qflow.security.dto.ApiKeyResponse;
import tech.ztsolutions.qflow.security.dto.CreateApiKeyRequest;
import tech.ztsolutions.qflow.security.dto.CreatedApiKeyResponse;

@Slf4j
@Service
public class ApiKeyService {

	private static final String HMAC_ALGORITHM = "HmacSHA256";
	private static final String KEY_PREFIX_TAG = "qf_";
	private static final int RANDOM_BYTES = 32;
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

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
	public CreatedApiKeyResponse createKey(AuthenticatedTeacher owner, CreateApiKeyRequest request) {
		if (request.expiresAt() != null && !request.expiresAt().isAfter(Instant.now())) {
			throw new IllegalArgumentException("expiresAt must be in the future");
		}

		String rawKey = generateRawKey();
		String prefix = rawKey.substring(0, Math.min(12, rawKey.length()));
		String roles = normalizeRoles(request.roles(), owner.roles());

		ApiKey entity = new ApiKey();
		entity.setOwnerId(owner.id());
		entity.setOwnerEmail(owner.email());
		entity.setName(request.name().trim());
		entity.setKeyPrefix(prefix);
		entity.setKeyHash(hashKey(rawKey));
		entity.setRoles(roles);
		entity.setActive(true);
		entity.setExpiresAt(request.expiresAt());

		ApiKey saved = apiKeyRepository.save(entity);
		log.info("Created API key id={} prefix={} for owner={}", saved.getId(), saved.getKeyPrefix(), owner.id());
		return new CreatedApiKeyResponse(ApiKeyResponse.from(saved), rawKey);
	}

	@Transactional(readOnly = true)
	public List<ApiKeyResponse> listKeys(UUID ownerId) {
		return apiKeyRepository.findAllByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
				.map(ApiKeyResponse::from)
				.toList();
	}

	@Transactional
	public ApiKeyResponse revokeKey(UUID ownerId, UUID keyId) {
		ApiKey entity = apiKeyRepository.findByIdAndOwnerId(keyId, ownerId)
				.orElseThrow(() -> new EntityNotFoundException("API key not found: " + keyId));
		entity.setActive(false);
		ApiKey saved = apiKeyRepository.save(entity);
		log.info("Revoked API key id={} for owner={}", saved.getId(), ownerId);
		return ApiKeyResponse.from(saved);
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

	private String generateRawKey() {
		byte[] bytes = new byte[RANDOM_BYTES];
		SECURE_RANDOM.nextBytes(bytes);
		return KEY_PREFIX_TAG + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private String normalizeRoles(List<String> requested, List<String> fallback) {
		List<String> source = (requested == null || requested.isEmpty()) ? fallback : requested;
		List<String> cleaned = source.stream()
				.map(String::trim)
				.filter(r -> !r.isEmpty())
				.map(r -> r.startsWith("ROLE_") ? r : "ROLE_" + r)
				.distinct()
				.toList();
		return cleaned.isEmpty() ? "ROLE_TEACHER" : String.join(",", cleaned);
	}
}
