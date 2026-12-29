package tech.ztsolutions.qflow.domain.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tech.ztsolutions.qflow.common.entity.BaseEntity;
import tech.ztsolutions.qflow.domain.enums.QuestionType;

@Entity
@Table(name = "questions")
@Getter
@Setter
@NoArgsConstructor
public class Question extends BaseEntity {

	@Enumerated(EnumType.STRING)
	@Column(name = "type", nullable = false, length = 20)
	private QuestionType type;

	@Column(name = "body", nullable = false, columnDefinition = "TEXT")
	private String body;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "image_id")
	private Image image;

	@Column(name = "points", nullable = false)
	private int points = 1;

	@Column(name = "deleted_at")
	private Instant deletedAt;
}
