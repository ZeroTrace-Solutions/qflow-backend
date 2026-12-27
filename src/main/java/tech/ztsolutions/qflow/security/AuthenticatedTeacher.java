package tech.ztsolutions.qflow.security;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

public record AuthenticatedTeacher(
		UUID id,
		String email,
		List<String> roles,
		AuthMethod authMethod
) {

	public enum AuthMethod {
		JWT,
		API_KEY
	}

	public Collection<? extends GrantedAuthority> authorities() {
		return roles.stream()
				.map(String::trim)
				.filter(r -> !r.isEmpty())
				.map(r -> r.startsWith("ROLE_") ? r : "ROLE_" + r)
				.map(SimpleGrantedAuthority::new)
				.toList();
	}
}
