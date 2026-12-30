package tech.ztsolutions.qflow.domain.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tech.ztsolutions.qflow.domain.entity.Question;

public interface QuestionRepository extends JpaRepository<Question, UUID> {

	Page<Question> findAllByDeletedAtIsNullOrderByCreatedAtDesc(Pageable pageable);

	Optional<Question> findByIdAndDeletedAtIsNull(UUID id);
}
