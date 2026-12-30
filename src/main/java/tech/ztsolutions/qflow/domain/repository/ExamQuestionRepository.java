package tech.ztsolutions.qflow.domain.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import tech.ztsolutions.qflow.domain.entity.ExamQuestion;
import tech.ztsolutions.qflow.domain.entity.ExamQuestionId;

public interface ExamQuestionRepository extends JpaRepository<ExamQuestion, ExamQuestionId> {

	List<ExamQuestion> findAllByExamIdOrderByPositionAsc(UUID examId);

	void deleteByExamIdAndQuestionId(UUID examId, UUID questionId);
}
