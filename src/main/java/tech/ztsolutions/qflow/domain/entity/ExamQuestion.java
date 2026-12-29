package tech.ztsolutions.qflow.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "exam_questions")
@Getter
@Setter
@NoArgsConstructor
public class ExamQuestion {

	@EmbeddedId
	private ExamQuestionId id = new ExamQuestionId();

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("examId")
	@JoinColumn(name = "exam_id", nullable = false)
	private Exam exam;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("questionId")
	@JoinColumn(name = "question_id", nullable = false)
	private Question question;

	@Column(name = "position", nullable = false)
	private int position = 0;
}
