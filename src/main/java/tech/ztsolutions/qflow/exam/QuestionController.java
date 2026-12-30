package tech.ztsolutions.qflow.exam;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tech.ztsolutions.qflow.common.dto.PageResponse;
import tech.ztsolutions.qflow.exam.dto.CreateQuestionRequest;
import tech.ztsolutions.qflow.exam.dto.QuestionResponse;

@RestController
@RequestMapping("/api/v1/questions")
@RequiredArgsConstructor
@Tag(name = "Questions", description = "Question and option bank management (Choices, TrueFalse, Written)")
public class QuestionController {

	private final QuestionService questionService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create a question with options (JWT or X-API-Key)")
	public QuestionResponse create(@Valid @RequestBody CreateQuestionRequest request) {
		return questionService.createQuestion(request);
	}

	@GetMapping
	@Operation(summary = "List active questions (paginated)")
	public PageResponse<QuestionResponse> list(@PageableDefault(size = 20) Pageable pageable) {
		return questionService.listQuestions(pageable);
	}

	@GetMapping("/{questionId}")
	@Operation(summary = "Get a question and its options by ID")
	public QuestionResponse getById(@PathVariable UUID questionId) {
		return questionService.getQuestion(questionId);
	}

	@DeleteMapping("/{questionId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Soft-delete a question")
	public void delete(@PathVariable UUID questionId) {
		questionService.deleteQuestion(questionId);
	}
}
