package tech.ztsolutions.qflow.domain.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tech.ztsolutions.qflow.domain.entity.Exam;

public interface ExamRepository extends JpaRepository<Exam, UUID> {

	Page<Exam> findAllByCreatedByUserIdOrderByCreatedAtDesc(UUID tutorId, Pageable pageable);

	Optional<Exam> findByShareCode(String shareCode);

	boolean existsByShareCode(String shareCode);
}
