package tech.ztsolutions.qflow.exam;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tech.ztsolutions.qflow.domain.entity.Answer;
import tech.ztsolutions.qflow.domain.entity.Exam;
import tech.ztsolutions.qflow.domain.entity.ExamAttempt;
import tech.ztsolutions.qflow.domain.entity.LeaderBoard;
import tech.ztsolutions.qflow.domain.entity.LeaderBoardId;
import tech.ztsolutions.qflow.domain.entity.Option;
import tech.ztsolutions.qflow.domain.entity.Question;
import tech.ztsolutions.qflow.domain.entity.Student;
import tech.ztsolutions.qflow.domain.enums.AttemptStatus;
import tech.ztsolutions.qflow.domain.enums.QuestionType;
import tech.ztsolutions.qflow.domain.repository.AnswerRepository;
import tech.ztsolutions.qflow.domain.repository.ExamAttemptRepository;
import tech.ztsolutions.qflow.domain.repository.ExamQuestionRepository;
import tech.ztsolutions.qflow.domain.repository.ExamRepository;
import tech.ztsolutions.qflow.domain.repository.LeaderBoardRepository;
import tech.ztsolutions.qflow.domain.repository.OptionRepository;
import tech.ztsolutions.qflow.domain.repository.QuestionRepository;
import tech.ztsolutions.qflow.domain.repository.StudentRepository;
import tech.ztsolutions.qflow.exam.dto.AttemptResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamAttemptServiceTest {

	@Mock
	private ExamRepository examRepository;
	@Mock
	private StudentRepository studentRepository;
	@Mock
	private ExamQuestionRepository examQuestionRepository;
	@Mock
	private QuestionRepository questionRepository;
	@Mock
	private OptionRepository optionRepository;
	@Mock
	private ExamAttemptRepository attemptRepository;
	@Mock
	private AnswerRepository answerRepository;
	@Mock
	private LeaderBoardRepository leaderBoardRepository;

	private ExamAttemptService service;

	@BeforeEach
	void setUp() {
		service = new ExamAttemptService(
				examRepository, studentRepository, examQuestionRepository, questionRepository,
				optionRepository, attemptRepository, answerRepository, leaderBoardRepository
		);
	}

	@Test
	void startAttemptRejectsBeforeStartDate() {
		UUID examId = UUID.randomUUID();
		UUID studentId = UUID.randomUUID();

		Exam exam = new Exam();
		exam.setId(examId);
		exam.setStartDate(Instant.now().plusSeconds(3600));

		Student student = new Student();
		student.setUserId(studentId);

		when(examRepository.findById(examId)).thenReturn(Optional.of(exam));
		when(studentRepository.findById(studentId)).thenReturn(Optional.of(student));

		assertThatThrownBy(() -> service.startAttempt(examId, studentId))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("not started");
	}

	@Test
	void startAttemptRejectsRetryWhenNotRetriable() {
		UUID examId = UUID.randomUUID();
		UUID studentId = UUID.randomUUID();

		Exam exam = new Exam();
		exam.setId(examId);
		exam.setRetriable(false);

		Student student = new Student();
		student.setUserId(studentId);

		when(examRepository.findById(examId)).thenReturn(Optional.of(exam));
		when(studentRepository.findById(studentId)).thenReturn(Optional.of(student));
		when(attemptRepository.findByExamIdAndStudentUserIdAndStatus(examId, studentId, AttemptStatus.IN_PROGRESS))
				.thenReturn(Optional.empty());
		when(attemptRepository.countByExamIdAndStudentUserId(examId, studentId)).thenReturn(1L);

		assertThatThrownBy(() -> service.startAttempt(examId, studentId))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("does not allow multiple attempts");
	}

	@Test
	void submitAttemptGradesAnswersAndUpdatesLeaderBoard() {
		UUID examId = UUID.randomUUID();
		UUID studentId = UUID.randomUUID();
		UUID attemptId = UUID.randomUUID();

		Exam exam = new Exam();
		exam.setId(examId);

		Student student = new Student();
		student.setUserId(studentId);
		student.setName("Ada");

		ExamAttempt attempt = new ExamAttempt();
		attempt.setId(attemptId);
		attempt.setExam(exam);
		attempt.setStudent(student);
		attempt.setAttemptNumber(1);
		attempt.setStatus(AttemptStatus.IN_PROGRESS);
		attempt.setStartedAt(Instant.now().minusSeconds(120));

		Question q1 = new Question();
		q1.setId(UUID.randomUUID());
		q1.setType(QuestionType.Choices);
		q1.setPoints(5);
		Option correctOpt = new Option();
		correctOpt.setCorrect(true);
		correctOpt.setPoint(0); // falls back to question points (5)

		Question q2 = new Question();
		q2.setId(UUID.randomUUID());
		q2.setType(QuestionType.TrueFalse);
		q2.setPoints(2);
		Option wrongOpt = new Option();
		wrongOpt.setCorrect(false);
		wrongOpt.setPoint(0);

		Answer a1 = new Answer();
		a1.setAttempt(attempt);
		a1.setQuestion(q1);
		a1.setOption(correctOpt);

		Answer a2 = new Answer();
		a2.setAttempt(attempt);
		a2.setQuestion(q2);
		a2.setOption(wrongOpt);

		Answer a3 = new Answer(); // skipped
		a3.setAttempt(attempt);
		a3.setQuestion(q2);
		a3.setOption(null);

		when(attemptRepository.findById(attemptId)).thenReturn(Optional.of(attempt));
		when(answerRepository.findAllByAttemptId(attemptId)).thenReturn(List.of(a1, a2, a3));
		when(attemptRepository.save(any(ExamAttempt.class))).thenAnswer(inv -> inv.getArgument(0));
		when(leaderBoardRepository.findById(new LeaderBoardId(examId, studentId))).thenReturn(Optional.empty());

		AttemptResponse result = service.submitAttempt(attemptId, studentId);

		assertThat(result.score()).isEqualTo(5);
		assertThat(result.status()).isEqualTo(AttemptStatus.GRADED);
		assertThat(a1.getScore()).isEqualTo(5);
		assertThat(a2.getScore()).isZero();
		assertThat(a3.getScore()).isZero();

		ArgumentCaptor<LeaderBoard> lbCaptor = ArgumentCaptor.forClass(LeaderBoard.class);
		verify(leaderBoardRepository).save(lbCaptor.capture());
		assertThat(lbCaptor.getValue().getScore()).isEqualTo(5);
		assertThat(lbCaptor.getValue().getBestAttempt()).isEqualTo(attempt);
	}

	@Test
	void submitAttemptDoesNotOverwriteHigherLeaderBoardScore() {
		UUID examId = UUID.randomUUID();
		UUID studentId = UUID.randomUUID();
		UUID attemptId = UUID.randomUUID();

		Exam exam = new Exam();
		exam.setId(examId);

		Student student = new Student();
		student.setUserId(studentId);

		ExamAttempt attempt = new ExamAttempt();
		attempt.setId(attemptId);
		attempt.setExam(exam);
		attempt.setStudent(student);
		attempt.setStatus(AttemptStatus.IN_PROGRESS);
		attempt.setStartedAt(Instant.now().minusSeconds(60));

		LeaderBoard existing = new LeaderBoard();
		existing.setId(new LeaderBoardId(examId, studentId));
		existing.setScore(10);
		existing.setTimeTakenMins(1);

		when(attemptRepository.findById(attemptId)).thenReturn(Optional.of(attempt));
		when(answerRepository.findAllByAttemptId(attemptId)).thenReturn(List.of());
		when(attemptRepository.save(any(ExamAttempt.class))).thenAnswer(inv -> inv.getArgument(0));
		when(leaderBoardRepository.findById(new LeaderBoardId(examId, studentId))).thenReturn(Optional.of(existing));

		AttemptResponse result = service.submitAttempt(attemptId, studentId);

		assertThat(result.score()).isZero();
		verify(leaderBoardRepository, never()).save(any(LeaderBoard.class));
	}
}
