package tech.ztsolutions.qflow.domain.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "leader_boards")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
public class LeaderBoard {

	@EmbeddedId
	private LeaderBoardId id = new LeaderBoardId();

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("examId")
	@JoinColumn(name = "exam_id", nullable = false)
	private Exam exam;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("studentId")
	@JoinColumn(name = "student_id", nullable = false)
	private Student student;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "best_attempt_id")
	private ExamAttempt bestAttempt;

	@Column(name = "score", nullable = false)
	private int score = 0;

	@Column(name = "time_taken_mins")
	private Integer timeTakenMins;

	@Column(name = "logged_in")
	private Instant loggedIn;

	@Column(name = "finished_in")
	private Instant finishedIn;

	@CreatedDate
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;
}
