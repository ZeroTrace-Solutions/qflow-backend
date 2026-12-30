package tech.ztsolutions.qflow.exam;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.ztsolutions.qflow.common.dto.PageResponse;
import tech.ztsolutions.qflow.domain.entity.Answer;
import tech.ztsolutions.qflow.domain.entity.Exam;
import tech.ztsolutions.qflow.domain.entity.ExamAttempt;
import tech.ztsolutions.qflow.domain.entity.ExamQuestionId;
import tech.ztsolutions.qflow.domain.entity.LeaderBoard;
import tech.ztsolutions.qflow.domain.entity.LeaderBoardId;
import tech.ztsolutions.qflow.domain.entity.Option;
import tech.ztsolutions.qflow.domain.entity.Question;
import tech.ztsolutions.qflow.domain.entity.Student;
import tech.ztsolutions.qflow.domain.enums.AttemptStatus;
import tech.ztsolutions.qflow.domain.repository.AnswerRepository;
import tech.ztsolutions.qflow.domain.repository.ExamAttemptRepository;
import tech.ztsolutions.qflow.domain.repository.ExamQuestionRepository;
import tech.ztsolutions.qflow.domain.repository.ExamRepository;
import tech.ztsolutions.qflow.domain.repository.LeaderBoardRepository;
import tech.ztsolutions.qflow.domain.repository.OptionRepository;
import tech.ztsolutions.qflow.domain.repository.QuestionRepository;
import tech.ztsolutions.qflow.domain.repository.StudentRepository;
import tech.ztsolutions.qflow.exam.dto.AnswerResponse;
import tech.ztsolutions.qflow.exam.dto.AttemptResponse;
import tech.ztsolutions.qflow.exam.dto.LeaderBoardEntryResponse;
import tech.ztsolutions.qflow.exam.dto.SaveAnswerRequest;

@Service
@RequiredArgsConstructor
public class ExamAttemptService {

	private final ExamRepository examRepository;
	private final StudentRepository studentRepository;
	private final ExamQuestionRepository examQuestionRepository;
	private final QuestionRepository questionRepository;
	private final OptionRepository optionRepository;
	private final ExamAttemptRepository attemptRepository;
	private final AnswerRepository answerRepository;
	private final LeaderBoardRepository leaderBoardRepository;

	@Transactional
	public AttemptResponse startAttempt(UUID examId, UUID studentId) {
		Instant now = Instant.now();
		Exam exam = examRepository.findById(examId)
				.orElseThrow(() -> new EntityNotFoundException("Exam not found: " + examId));
		Student student = studentRepository.findById(studentId)
				.orElseThrow(() -> new EntityNotFoundException("Student not found: " + studentId));

		validateExamWindow(exam, now);

		var inProgress = attemptRepository.findByExamIdAndStudentUserIdAndStatus(examId, studentId, AttemptStatus.IN_PROGRESS);
		if (inProgress.isPresent()) {
			return AttemptResponse.from(inProgress.get());
		}

		long existingCount = attemptRepository.countByExamIdAndStudentUserId(examId, studentId);
		if (existingCount > 0 && !exam.isRetriable()) {
			throw new IllegalStateException("This exam does not allow multiple attempts");
		}

		ExamAttempt attempt = new ExamAttempt();
		attempt.setExam(exam);
		attempt.setStudent(student);
		attempt.setAttemptNumber((int) existingCount + 1);
		attempt.setStatus(AttemptStatus.IN_PROGRESS);
		attempt.setScore(0);
		attempt.setStartedAt(now);

		return AttemptResponse.from(attemptRepository.save(attempt));
	}

	@Transactional
	public AnswerResponse saveAnswer(UUID attemptId, UUID studentId, SaveAnswerRequest request) {
		Instant now = Instant.now();
		ExamAttempt attempt = findOwnedAttempt(attemptId, studentId);
		ensureInProgress(attempt);
		ensureWithinDuration(attempt, now);

		UUID examId = attempt.getExam().getId();
		if (!examQuestionRepository.existsById(new ExamQuestionId(examId, request.questionId()))) {
			throw new IllegalArgumentException("Question does not belong to this exam");
		}

		Question question = questionRepository.findByIdAndDeletedAtIsNull(request.questionId())
				.orElseThrow(() -> new EntityNotFoundException("Question not found: " + request.questionId()));

		Option option = null;
		if (request.optionId() != null) {
			option = optionRepository.findById(request.optionId())
					.orElseThrow(() -> new EntityNotFoundException("Option not found: " + request.optionId()));
			if (!option.getQuestion().getId().equals(question.getId())) {
				throw new IllegalArgumentException("Option does not belong to the specified question");
			}
		}

		Answer answer = answerRepository.findByAttemptIdAndQuestionId(attemptId, question.getId())
				.orElseGet(() -> {
					Answer created = new Answer();
					created.setAttempt(attempt);
					created.setStudent(attempt.getStudent());
					created.setQuestion(question);
					return created;
				});

		answer.setOption(option);
		answer.setScore(0); // Final score computed on submit

		return AnswerResponse.from(answerRepository.save(answer));
	}

	@Transactional
	public AttemptResponse submitAttempt(UUID attemptId, UUID studentId) {
		Instant now = Instant.now();
		ExamAttempt attempt = findOwnedAttempt(attemptId, studentId);
		ensureInProgress(attempt);

		List<Answer> answers = answerRepository.findAllByAttemptId(attemptId);
		int totalScore = 0;

		for (Answer answer : answers) {
			int earned = scoreAnswer(answer);
			answer.setScore(earned);
			totalScore += earned;
		}
		answerRepository.saveAll(answers);

		attempt.setScore(totalScore);
		attempt.setSubmittedAt(now);
		attempt.setStatus(AttemptStatus.GRADED);
		ExamAttempt saved = attemptRepository.save(attempt);

		upsertLeaderBoard(saved, now);
		return AttemptResponse.from(saved);
	}

	@Transactional(readOnly = true)
	public List<AttemptResponse> getStudentAttempts(UUID examId, UUID studentId) {
		return attemptRepository.findAllByExamIdAndStudentUserIdOrderByAttemptNumberDesc(examId, studentId).stream()
				.map(AttemptResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public PageResponse<LeaderBoardEntryResponse> getLeaderBoard(UUID examId, Pageable pageable) {
		var page = leaderBoardRepository
				.findAllByExamIdOrderByScoreDescTimeTakenMinsAscCreatedAtAsc(examId, pageable)
				.map(LeaderBoardEntryResponse::from);
		return PageResponse.from(page);
	}

	private int scoreAnswer(Answer answer) {
		Option selected = answer.getOption();
		if (selected == null || !selected.isCorrect()) {
			return 0;
		}
		return selected.getPoint() > 0 ? selected.getPoint() : answer.getQuestion().getPoints();
	}

	private void upsertLeaderBoard(ExamAttempt attempt, Instant submittedAt) {
		UUID examId = attempt.getExam().getId();
		UUID studentId = attempt.getStudent().getUserId();
		int timeTakenMins = (int) Math.max(0, Duration.between(attempt.getStartedAt(), submittedAt).toMinutes());

		LeaderBoardId id = new LeaderBoardId(examId, studentId);
		LeaderBoard entry = leaderBoardRepository.findById(id).orElse(null);

		if (entry == null) {
			entry = new LeaderBoard();
			entry.setId(id);
			entry.setExam(attempt.getExam());
			entry.setStudent(attempt.getStudent());
			applyAttemptToLeaderBoard(entry, attempt, timeTakenMins, submittedAt);
			leaderBoardRepository.save(entry);
			return;
		}

		boolean isBetterScore = attempt.getScore() > entry.getScore();
		boolean isTieAndFaster = attempt.getScore() == entry.getScore()
				&& (entry.getTimeTakenMins() == null || timeTakenMins < entry.getTimeTakenMins());

		if (isBetterScore || isTieAndFaster) {
			applyAttemptToLeaderBoard(entry, attempt, timeTakenMins, submittedAt);
			leaderBoardRepository.save(entry);
		}
	}

	private void applyAttemptToLeaderBoard(
			LeaderBoard entry,
			ExamAttempt attempt,
			int timeTakenMins,
			Instant submittedAt
	) {
		entry.setBestAttempt(attempt);
		entry.setScore(attempt.getScore());
		entry.setTimeTakenMins(timeTakenMins);
		entry.setLoggedIn(attempt.getStartedAt());
		entry.setFinishedIn(submittedAt);
	}

	private ExamAttempt findOwnedAttempt(UUID attemptId, UUID studentId) {
		ExamAttempt attempt = attemptRepository.findById(attemptId)
				.orElseThrow(() -> new EntityNotFoundException("Attempt not found: " + attemptId));
		if (!attempt.getStudent().getUserId().equals(studentId)) {
			throw new AccessDeniedException("You do not own this attempt");
		}
		return attempt;
	}

	private void validateExamWindow(Exam exam, Instant now) {
		if (exam.getStartDate() != null && now.isBefore(exam.getStartDate())) {
			throw new IllegalStateException("This exam has not started yet");
		}
		if (exam.getEndDate() != null && now.isAfter(exam.getEndDate())) {
			throw new IllegalStateException("This exam has already ended");
		}
	}

	private void ensureInProgress(ExamAttempt attempt) {
		if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
			throw new IllegalStateException("Attempt is already " + attempt.getStatus());
		}
	}

	private void ensureWithinDuration(ExamAttempt attempt, Instant now) {
		Integer durationSeconds = attempt.getExam().getDurationSeconds();
		if (durationSeconds != null && durationSeconds > 0) {
			Instant deadline = attempt.getStartedAt().plusSeconds(durationSeconds);
			if (now.isAfter(deadline)) {
				throw new IllegalStateException("Exam attempt time limit has expired");
			}
		}
	}
}
