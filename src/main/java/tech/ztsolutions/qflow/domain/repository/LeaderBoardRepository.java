package tech.ztsolutions.qflow.domain.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tech.ztsolutions.qflow.domain.entity.LeaderBoard;
import tech.ztsolutions.qflow.domain.entity.LeaderBoardId;

public interface LeaderBoardRepository extends JpaRepository<LeaderBoard, LeaderBoardId> {

	List<LeaderBoard> findAllByExamIdOrderByScoreDescTimeTakenMinsAscCreatedAtAsc(UUID examId);

	Page<LeaderBoard> findAllByExamIdOrderByScoreDescTimeTakenMinsAscCreatedAtAsc(UUID examId, Pageable pageable);
}
