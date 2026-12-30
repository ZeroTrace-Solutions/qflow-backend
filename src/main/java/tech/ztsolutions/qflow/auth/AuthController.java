package tech.ztsolutions.qflow.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tech.ztsolutions.qflow.auth.dto.AuthResponse;
import tech.ztsolutions.qflow.auth.dto.AuthUserResponse;
import tech.ztsolutions.qflow.auth.dto.LoginRequest;
import tech.ztsolutions.qflow.auth.dto.RegisterRequest;
import tech.ztsolutions.qflow.security.AuthenticatedTeacher;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Register, login, and inspect the current authenticated user")
public class AuthController {

	private final AuthService authService;

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Register a new tutor or student account and return a JWT")
	public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
		return authService.register(request);
	}

	@PostMapping("/login")
	@Operation(summary = "Authenticate with email and password and return a JWT")
	public AuthResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}

	@GetMapping("/me")
	@Operation(summary = "Get the currently authenticated user profile")
	public AuthUserResponse me(@AuthenticationPrincipal AuthenticatedTeacher principal) {
		return authService.getCurrentUser(principal.id());
	}
}
