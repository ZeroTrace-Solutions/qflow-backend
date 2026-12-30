package tech.ztsolutions.qflow.domain.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import tech.ztsolutions.qflow.domain.entity.Answer;

public interface AnswerRepository extends JpaRepository<Answer, UUID> {

	List<Answer> findAllByAttemptId(UUID attemptId);

	Optional<Answer> findByAttemptIdAndQuestionId(UUID attemptId, UUID questionId);
}
