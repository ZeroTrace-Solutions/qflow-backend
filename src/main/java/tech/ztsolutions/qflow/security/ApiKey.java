package tech.ztsolutions.qflow.security;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tech.ztsolutions.qflow.common.entity.BaseEntity;

@Entity
@Table(name = "api_keys")
@Getter
@Setter
@NoArgsConstructor
public class ApiKey extends BaseEntity {

	@Column(name = "owner_id", nullable = false)
	private UUID ownerId;

	@Column(name = "owner_email", nullable = false, length = 255)
	private String ownerEmail;

	@Column(name = "name", nullable = false, length = 100)
	private String name;

	@Column(name = "key_prefix", nullable = false, length = 16)
	private String keyPrefix;

	@Column(name = "key_hash", nullable = false, unique = true, length = 64)
	private String keyHash;

	@Column(name = "roles", nullable = false, length = 255)
	private String roles = "ROLE_TEACHER";

	@Column(name = "active", nullable = false)
	private boolean active = true;

	@Column(name = "expires_at")
	private Instant expiresAt;

	@Column(name = "last_used_at")
	private Instant lastUsedAt;

	public boolean isUsable(Instant now) {
		return active && (expiresAt == null || expiresAt.isAfter(now));
	}
}
