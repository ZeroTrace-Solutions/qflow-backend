package tech.ztsolutions.qflow.auth.dto;

import java.util.List;
import java.util.UUID;

public record AuthUserResponse(
		UUID id,
		String username,
		String email,
		String name,
		List<String> roles
) {
}
