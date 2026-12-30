package tech.ztsolutions.qflow.security;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tech.ztsolutions.qflow.config.AppProperties;
import tech.ztsolutions.qflow.security.dto.CreateApiKeyRequest;
import tech.ztsolutions.qflow.security.dto.CreatedApiKeyResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiKeyServiceTest {

	@Mock
	private ApiKeyRepository apiKeyRepository;

	private ApiKeyService apiKeyService;

	@BeforeEach
	void setUp() {
		AppProperties props = new AppProperties(
				new AppProperties.Security("jwt-secret-placeholder-min-32-chars!!", "test-pepper-secret"),
				new AppProperties.Cors(List.of()),
				new AppProperties.Cloudinary("", "", "", "qflow")
		);
		apiKeyService = new ApiKeyService(apiKeyRepository, props);
	}

	@Test
	void createKeyStoresOnlyHashAndPrefixNotRawKey() {
		UUID ownerId = UUID.randomUUID();
		var owner = new AuthenticatedTeacher(ownerId, "tutor@ztsolutions.tech",
				List.of("ROLE_TEACHER"), AuthenticatedTeacher.AuthMethod.JWT);

		when(apiKeyRepository.save(any(ApiKey.class))).thenAnswer(inv -> {
			ApiKey saved = inv.getArgument(0);
			saved.setId(UUID.randomUUID());
			return saved;
		});

		CreatedApiKeyResponse response = apiKeyService.createKey(
				owner,
				new CreateApiKeyRequest("AI Agent", Instant.now().plusSeconds(3600), List.of("TEACHER"))
		);

		ArgumentCaptor<ApiKey> captor = ArgumentCaptor.forClass(ApiKey.class);
		verify(apiKeyRepository).save(captor.capture());
		ApiKey persisted = captor.getValue();

		assertThat(response.rawKey()).startsWith("qf_");
		assertThat(persisted.getKeyHash()).isNotEqualTo(response.rawKey());
		assertThat(persisted.getKeyHash()).isEqualTo(apiKeyService.hashKey(response.rawKey()));
		assertThat(persisted.getKeyPrefix()).isEqualTo(response.rawKey().substring(0, 12));
		assertThat(persisted.isActive()).isTrue();
	}

	@Test
	void authenticateValidKeyUpdatesLastUsedAt() {
		String rawKey = "qf_test_secret_key_123";
		String hash = apiKeyService.hashKey(rawKey);

		ApiKey stored = new ApiKey();
		stored.setId(UUID.randomUUID());
		stored.setOwnerId(UUID.randomUUID());
		stored.setOwnerEmail("tutor@ztsolutions.tech");
		stored.setKeyHash(hash);
		stored.setRoles("ROLE_TEACHER");
		stored.setActive(true);

		when(apiKeyRepository.findActiveByKeyHash(eq(hash), any(Instant.class)))
				.thenReturn(Optional.of(stored));

		Optional<AuthenticatedTeacher> auth = apiKeyService.authenticate(rawKey);

		assertThat(auth).isPresent();
		assertThat(auth.get().id()).isEqualTo(stored.getOwnerId());
		assertThat(auth.get().authMethod()).isEqualTo(AuthenticatedTeacher.AuthMethod.API_KEY);
		assertThat(stored.getLastUsedAt()).isNotNull();
	}

	@Test
	void authenticateUnknownKeyReturnsEmpty() {
		when(apiKeyRepository.findActiveByKeyHash(any(), any(Instant.class)))
				.thenReturn(Optional.empty());

		assertThat(apiKeyService.authenticate("qf_unknown")).isEmpty();
	}
}
