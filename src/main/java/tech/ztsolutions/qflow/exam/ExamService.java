package tech.ztsolutions.qflow.exam;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.ztsolutions.qflow.common.dto.PageResponse;
import tech.ztsolutions.qflow.domain.entity.Exam;
import tech.ztsolutions.qflow.domain.entity.ExamQuestion;
import tech.ztsolutions.qflow.domain.entity.ExamQuestionId;
import tech.ztsolutions.qflow.domain.entity.Option;
import tech.ztsolutions.qflow.domain.entity.Question;
import tech.ztsolutions.qflow.domain.entity.Tutor;
import tech.ztsolutions.qflow.domain.repository.ExamQuestionRepository;
import tech.ztsolutions.qflow.domain.repository.ExamRepository;
import tech.ztsolutions.qflow.domain.repository.OptionRepository;
import tech.ztsolutions.qflow.domain.repository.QuestionRepository;
import tech.ztsolutions.qflow.domain.repository.TutorRepository;
import tech.ztsolutions.qflow.exam.dto.AttachQuestionsRequest;
import tech.ztsolutions.qflow.exam.dto.CreateExamRequest;
import tech.ztsolutions.qflow.exam.dto.ExamQuestionItemRequest;
import tech.ztsolutions.qflow.exam.dto.ExamQuestionResponse;
import tech.ztsolutions.qflow.exam.dto.ExamResponse;
import tech.ztsolutions.qflow.exam.dto.OptionResponse;
import tech.ztsolutions.qflow.exam.dto.QuestionResponse;
import tech.ztsolutions.qflow.exam.dto.UpdateExamRequest;
import tech.ztsolutions.qflow.image.ImageService;

@Service
@RequiredArgsConstructor
public class ExamService {

	private static final String SHARE_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
	private static final int SHARE_CODE_LENGTH = 8;
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	private final ExamRepository examRepository;
	private final TutorRepository tutorRepository;
	private final QuestionRepository questionRepository;
	private final OptionRepository optionRepository;
	private final ExamQuestionRepository examQuestionRepository;
	private final ImageService imageService;

	@Transactional
	public ExamResponse createExam(UUID tutorId, CreateExamRequest request) {
		Tutor tutor = tutorRepository.findById(tutorId)
				.orElseThrow(() -> new EntityNotFoundException("Tutor not found: " + tutorId));

		validateSchedule(request.startDate(), request.endDate());

		Exam exam = new Exam();
		exam.setTitle(request.title().trim());
		exam.setDescription(request.description());
		exam.setCreatedBy(tutor);
		exam.setStartDate(request.startDate());
		exam.setEndDate(request.endDate());
		exam.setRetriable(Boolean.TRUE.equals(request.retriable()));
		applyDurationSeconds(exam, request.durationSeconds());

		if (request.imageId() != null) {
			exam.setImage(imageService.getEntityById(request.imageId()));
		}

		return ExamResponse.from(examRepository.save(exam));
	}

	@Transactional(readOnly = true)
	public ExamResponse getExam(UUID examId) {
		return ExamResponse.from(findExam(examId));
	}

	@Transactional(readOnly = true)
	public ExamResponse getExamByShareCode(String shareCode) {
		Exam exam = examRepository.findByShareCode(shareCode.trim().toUpperCase())
				.orElseThrow(() -> new EntityNotFoundException("Exam not found for share code: " + shareCode));
		return ExamResponse.from(exam);
	}

	@Transactional(readOnly = true)
	public PageResponse<ExamResponse> listExamsByTutor(UUID tutorId, Pageable pageable) {
		var page = examRepository.findAllByCreatedByUserIdOrderByCreatedAtDesc(tutorId, pageable)
				.map(ExamResponse::from);
		return PageResponse.from(page);
	}

	@Transactional
	public ExamResponse updateExam(UUID tutorId, UUID examId, UpdateExamRequest request) {
		Exam exam = findOwnedExam(tutorId, examId);

		var newStart = request.startDate() != null ? request.startDate() : exam.getStartDate();
		var newEnd = request.endDate() != null ? request.endDate() : exam.getEndDate();
		validateSchedule(newStart, newEnd);

		if (request.title() != null && !request.title().isBlank()) {
			exam.setTitle(request.title().trim());
		}
		if (request.description() != null) {
			exam.setDescription(request.description());
		}
		if (request.startDate() != null) {
			exam.setStartDate(request.startDate());
		}
		if (request.endDate() != null) {
			exam.setEndDate(request.endDate());
		}
		if (request.durationSeconds() != null) {
			applyDurationSeconds(exam, request.durationSeconds());
		}
		if (request.retriable() != null) {
			exam.setRetriable(request.retriable());
		}
		if (request.imageId() != null) {
			exam.setImage(imageService.getEntityById(request.imageId()));
		}

		return ExamResponse.from(examRepository.save(exam));
	}

	@Transactional
	public ExamResponse publishExam(UUID tutorId, UUID examId) {
		Exam exam = findOwnedExam(tutorId, examId);
		if (exam.getShareCode() == null || exam.getShareCode().isBlank()) {
			exam.setShareCode(generateUniqueShareCode());
		}
		return ExamResponse.from(examRepository.save(exam));
	}

	@Transactional
	public void deleteExam(UUID tutorId, UUID examId) {
		Exam exam = findOwnedExam(tutorId, examId);
		examRepository.delete(exam);
	}

	@Transactional
	public List<ExamQuestionResponse> attachQuestions(UUID tutorId, UUID examId, AttachQuestionsRequest request) {
		Exam exam = findOwnedExam(tutorId, examId);
		List<ExamQuestion> toSave = new ArrayList<>();

		for (ExamQuestionItemRequest item : request.questions()) {
			Question question = questionRepository.findByIdAndDeletedAtIsNull(item.questionId())
					.orElseThrow(() -> new EntityNotFoundException("Question not found: " + item.questionId()));

			ExamQuestionId id = new ExamQuestionId(exam.getId(), question.getId());
			ExamQuestion eq = examQuestionRepository.findById(id).orElseGet(() -> {
				ExamQuestion created = new ExamQuestion();
				created.setId(id);
				created.setExam(exam);
				created.setQuestion(question);
				return created;
			});
			eq.setPosition(item.position());
			toSave.add(eq);
		}

		examQuestionRepository.saveAll(toSave);
		return getExamQuestions(examId, true);
	}

	@Transactional
	public void detachQuestion(UUID tutorId, UUID examId, UUID questionId) {
		findOwnedExam(tutorId, examId);
		examQuestionRepository.deleteByExamIdAndQuestionId(examId, questionId);
	}

	@Transactional(readOnly = true)
	public List<ExamQuestionResponse> getExamQuestions(UUID examId, boolean includeAnswers) {
		findExam(examId);
		List<ExamQuestion> links = examQuestionRepository.findAllByExamIdOrderByPositionAsc(examId);
		return links.stream()
				.map(link -> {
					Question q = link.getQuestion();
					List<Option> options = optionRepository.findAllByQuestionIdOrderByCreatedAtAsc(q.getId());
					List<OptionResponse> optionDtos = options.stream()
							.map(o -> OptionResponse.from(o, includeAnswers))
							.toList();
					return new ExamQuestionResponse(link.getPosition(), QuestionResponse.from(q, optionDtos));
				})
				.toList();
	}

	Exam findExam(UUID examId) {
		return examRepository.findById(examId)
				.orElseThrow(() -> new EntityNotFoundException("Exam not found: " + examId));
	}

	private Exam findOwnedExam(UUID tutorId, UUID examId) {
		Exam exam = findExam(examId);
		if (!exam.getCreatedBy().getUserId().equals(tutorId)) {
			throw new AccessDeniedException("You do not own this exam");
		}
		return exam;
	}

	private void validateSchedule(java.time.Instant start, java.time.Instant end) {
		if (start != null && end != null && end.isBefore(start)) {
			throw new IllegalArgumentException("endDate must not be before startDate");
		}
	}

	private void applyDurationSeconds(Exam exam, Integer durationSeconds) {
		exam.setDurationSeconds(durationSeconds);
		if (durationSeconds != null) {
			exam.setDurationMins((int) Math.ceil(durationSeconds / 60.0));
		}
	}

	private String generateUniqueShareCode() {
		for (int attempt = 0; attempt < 20; attempt++) {
			StringBuilder sb = new StringBuilder(SHARE_CODE_LENGTH);
			for (int i = 0; i < SHARE_CODE_LENGTH; i++) {
				sb.append(SHARE_CODE_ALPHABET.charAt(SECURE_RANDOM.nextInt(SHARE_CODE_ALPHABET.length())));
			}
			String candidate = sb.toString();
			if (!examRepository.existsByShareCode(candidate)) {
				return candidate;
			}
		}
		throw new IllegalStateException("Unable to generate a unique share code");
	}
}
