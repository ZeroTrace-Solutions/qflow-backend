package tech.ztsolutions.qflow.domain.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import tech.ztsolutions.qflow.domain.entity.Option;

public interface OptionRepository extends JpaRepository<Option, UUID> {

	List<Option> findAllByQuestionIdOrderByCreatedAtAsc(UUID questionId);

	void deleteAllByQuestionId(UUID questionId);
}
