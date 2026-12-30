package tech.ztsolutions.qflow.security;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tech.ztsolutions.qflow.security.dto.ApiKeyResponse;
import tech.ztsolutions.qflow.security.dto.CreateApiKeyRequest;
import tech.ztsolutions.qflow.security.dto.CreatedApiKeyResponse;

@RestController
@RequestMapping("/api/v1/api-keys")
@RequiredArgsConstructor
@Tag(name = "API Keys", description = "Manage X-API-Key credentials for AI agents and external integrations")
public class ApiKeyController {

	private final ApiKeyService apiKeyService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create a new API key (raw key is returned only once)")
	public CreatedApiKeyResponse create(
			@AuthenticationPrincipal AuthenticatedTeacher principal,
			@Valid @RequestBody CreateApiKeyRequest request
	) {
		return apiKeyService.createKey(principal, request);
	}

	@GetMapping
	@Operation(summary = "List API keys owned by the authenticated tutor (masked/prefix only)")
	public List<ApiKeyResponse> list(@AuthenticationPrincipal AuthenticatedTeacher principal) {
		return apiKeyService.listKeys(principal.id());
	}

	@DeleteMapping("/{id}")
	@Operation(summary = "Revoke an API key owned by the authenticated tutor")
	public ApiKeyResponse revoke(
			@AuthenticationPrincipal AuthenticatedTeacher principal,
			@PathVariable UUID id
	) {
		return apiKeyService.revokeKey(principal.id(), id);
	}
}
