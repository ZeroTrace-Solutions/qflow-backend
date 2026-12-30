package tech.ztsolutions.qflow.domain.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import tech.ztsolutions.qflow.domain.entity.ExamAttempt;
import tech.ztsolutions.qflow.domain.enums.AttemptStatus;

public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, UUID> {

	List<ExamAttempt> findAllByExamIdAndStudentUserIdOrderByAttemptNumberDesc(UUID examId, UUID studentId);

	Optional<ExamAttempt> findTopByExamIdAndStudentUserIdOrderByAttemptNumberDesc(UUID examId, UUID studentId);

	Optional<ExamAttempt> findByExamIdAndStudentUserIdAndStatus(UUID examId, UUID studentId, AttemptStatus status);

	long countByExamIdAndStudentUserId(UUID examId, UUID studentId);
}
