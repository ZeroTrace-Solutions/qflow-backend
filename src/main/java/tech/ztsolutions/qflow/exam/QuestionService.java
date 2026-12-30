package tech.ztsolutions.qflow.exam;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.ztsolutions.qflow.common.dto.PageResponse;
import tech.ztsolutions.qflow.domain.entity.Option;
import tech.ztsolutions.qflow.domain.entity.Question;
import tech.ztsolutions.qflow.domain.enums.QuestionType;
import tech.ztsolutions.qflow.domain.repository.OptionRepository;
import tech.ztsolutions.qflow.domain.repository.QuestionRepository;
import tech.ztsolutions.qflow.exam.dto.CreateOptionRequest;
import tech.ztsolutions.qflow.exam.dto.CreateQuestionRequest;
import tech.ztsolutions.qflow.exam.dto.OptionResponse;
import tech.ztsolutions.qflow.exam.dto.QuestionResponse;
import tech.ztsolutions.qflow.image.ImageService;

@Service
@RequiredArgsConstructor
public class QuestionService {

	private final QuestionRepository questionRepository;
	private final OptionRepository optionRepository;
	private final ImageService imageService;

	@Transactional
	public QuestionResponse createQuestion(CreateQuestionRequest request) {
		validateOptions(request.type(), request.options());

		Question question = new Question();
		question.setType(request.type());
		question.setBody(request.body().trim());
		question.setPoints(request.points() != null ? request.points() : 1);
		if (request.imageId() != null) {
			question.setImage(imageService.getEntityById(request.imageId()));
		}

		Question savedQuestion = questionRepository.save(question);
		List<Option> savedOptions = new ArrayList<>();

		if (request.options() != null && !request.options().isEmpty()) {
			for (CreateOptionRequest optReq : request.options()) {
				Option option = new Option();
				option.setQuestion(savedQuestion);
				option.setBody(optReq.body().trim());
				option.setCorrect(optReq.correct());
				option.setPoint(optReq.point() != null ? optReq.point() : (optReq.correct() ? savedQuestion.getPoints() : 0));
				if (optReq.imageId() != null) {
					option.setImage(imageService.getEntityById(optReq.imageId()));
				}
				savedOptions.add(option);
			}
			savedOptions = optionRepository.saveAll(savedOptions);
		}

		List<OptionResponse> optionDtos = savedOptions.stream()
				.map(o -> OptionResponse.from(o, true))
				.toList();
		return QuestionResponse.from(savedQuestion, optionDtos);
	}

	@Transactional(readOnly = true)
	public QuestionResponse getQuestion(UUID questionId) {
		Question question = questionRepository.findByIdAndDeletedAtIsNull(questionId)
				.orElseThrow(() -> new EntityNotFoundException("Question not found: " + questionId));
		List<OptionResponse> options = optionRepository.findAllByQuestionIdOrderByCreatedAtAsc(questionId).stream()
				.map(o -> OptionResponse.from(o, true))
				.toList();
		return QuestionResponse.from(question, options);
	}

	@Transactional(readOnly = true)
	public PageResponse<QuestionResponse> listQuestions(Pageable pageable) {
		var page = questionRepository.findAllByDeletedAtIsNullOrderByCreatedAtDesc(pageable)
				.map(q -> {
					List<OptionResponse> options = optionRepository.findAllByQuestionIdOrderByCreatedAtAsc(q.getId())
							.stream()
							.map(o -> OptionResponse.from(o, true))
							.toList();
					return QuestionResponse.from(q, options);
				});
		return PageResponse.from(page);
	}

	@Transactional
	public void deleteQuestion(UUID questionId) {
		Question question = questionRepository.findByIdAndDeletedAtIsNull(questionId)
				.orElseThrow(() -> new EntityNotFoundException("Question not found: " + questionId));
		question.setDeletedAt(Instant.now());
		questionRepository.save(question);
	}

	private void validateOptions(QuestionType type, List<CreateOptionRequest> options) {
		if (type == QuestionType.Written) {
			return;
		}
		if (options == null || options.size() < 2) {
			throw new IllegalArgumentException(type + " questions require at least 2 options");
		}
		long correctCount = options.stream().filter(CreateOptionRequest::correct).count();
		if (correctCount < 1) {
			throw new IllegalArgumentException(type + " questions require at least 1 correct option");
		}
		if (type == QuestionType.TrueFalse) {
			if (options.size() != 2) {
				throw new IllegalArgumentException("TrueFalse questions must have exactly 2 options (True and False)");
			}
			if (correctCount != 1) {
				throw new IllegalArgumentException("TrueFalse questions must have exactly 1 correct option");
			}
			Set<String> normalized = options.stream()
					.map(o -> o.body().trim().toLowerCase())
					.collect(Collectors.toSet());
			if (!normalized.equals(Set.of("true", "false"))) {
				throw new IllegalArgumentException("TrueFalse options must be labeled 'True' and 'False'");
			}
		}
	}
}
