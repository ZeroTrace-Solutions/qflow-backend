package tech.ztsolutions.qflow.security;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApiKeyRepository extends JpaRepository<ApiKey, UUID> {

	@Query("""
			SELECT k FROM ApiKey k
			WHERE k.keyHash = :keyHash
			  AND k.active = true
			  AND (k.expiresAt IS NULL OR k.expiresAt > :now)
			""")
	Optional<ApiKey> findActiveByKeyHash(@Param("keyHash") String keyHash, @Param("now") Instant now);

	List<ApiKey> findAllByOwnerIdOrderByCreatedAtDesc(UUID ownerId);

	Optional<ApiKey> findByIdAndOwnerId(UUID id, UUID ownerId);
}
