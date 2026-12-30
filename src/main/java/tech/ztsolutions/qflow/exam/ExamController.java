package tech.ztsolutions.qflow.exam;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tech.ztsolutions.qflow.common.dto.PageResponse;
import tech.ztsolutions.qflow.exam.dto.AttachQuestionsRequest;
import tech.ztsolutions.qflow.exam.dto.CreateExamRequest;
import tech.ztsolutions.qflow.exam.dto.ExamQuestionResponse;
import tech.ztsolutions.qflow.exam.dto.ExamResponse;
import tech.ztsolutions.qflow.exam.dto.LeaderBoardEntryResponse;
import tech.ztsolutions.qflow.exam.dto.UpdateExamRequest;
import tech.ztsolutions.qflow.security.AuthenticatedTeacher;

@RestController
@RequestMapping("/api/v1/exams")
@RequiredArgsConstructor
@Tag(name = "Exams", description = "Exam management, publishing, question ordering, and leaderboards")
public class ExamController {

	private final ExamService examService;
	private final ExamAttemptService examAttemptService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create a new exam (JWT or X-API-Key)")
	public ExamResponse create(
			@AuthenticationPrincipal AuthenticatedTeacher principal,
			@Valid @RequestBody CreateExamRequest request
	) {
		return examService.createExam(principal.id(), request);
	}

	@GetMapping
	@Operation(summary = "List exams owned by the authenticated tutor")
	public PageResponse<ExamResponse> listMine(
			@AuthenticationPrincipal AuthenticatedTeacher principal,
			@PageableDefault(size = 20) Pageable pageable
	) {
		return examService.listExamsByTutor(principal.id(), pageable);
	}

	@GetMapping("/{examId}")
	@Operation(summary = "Get exam details by ID")
	public ExamResponse getById(@PathVariable UUID examId) {
		return examService.getExam(examId);
	}

	@GetMapping("/share/{shareCode}")
	@Operation(summary = "Get exam details by share code")
	public ExamResponse getByShareCode(@PathVariable String shareCode) {
		return examService.getExamByShareCode(shareCode);
	}

	@PutMapping("/{examId}")
	@Operation(summary = "Update an exam owned by the authenticated tutor")
	public ExamResponse update(
			@AuthenticationPrincipal AuthenticatedTeacher principal,
			@PathVariable UUID examId,
			@Valid @RequestBody UpdateExamRequest request
	) {
		return examService.updateExam(principal.id(), examId, request);
	}

	@PostMapping("/{examId}/publish")
	@Operation(summary = "Publish an exam and generate a unique share code")
	public ExamResponse publish(
			@AuthenticationPrincipal AuthenticatedTeacher principal,
			@PathVariable UUID examId
	) {
		return examService.publishExam(principal.id(), examId);
	}

	@DeleteMapping("/{examId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Delete an exam owned by the authenticated tutor")
	public void delete(
			@AuthenticationPrincipal AuthenticatedTeacher principal,
			@PathVariable UUID examId
	) {
		examService.deleteExam(principal.id(), examId);
	}

	@PutMapping("/{examId}/questions")
	@Operation(summary = "Attach or reorder questions on an exam")
	public List<ExamQuestionResponse> attachQuestions(
			@AuthenticationPrincipal AuthenticatedTeacher principal,
			@PathVariable UUID examId,
			@Valid @RequestBody AttachQuestionsRequest request
	) {
		return examService.attachQuestions(principal.id(), examId, request);
	}

	@GetMapping("/{examId}/questions")
	@Operation(summary = "List ordered questions for an exam")
	public List<ExamQuestionResponse> getQuestions(
			@PathVariable UUID examId,
			@RequestParam(defaultValue = "false") boolean includeAnswers
	) {
		return examService.getExamQuestions(examId, includeAnswers);
	}

	@DeleteMapping("/{examId}/questions/{questionId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Detach a question from an exam")
	public void detachQuestion(
			@AuthenticationPrincipal AuthenticatedTeacher principal,
			@PathVariable UUID examId,
			@PathVariable UUID questionId
	) {
		examService.detachQuestion(principal.id(), examId, questionId);
	}

	@GetMapping("/{examId}/leaderboard")
	@Operation(summary = "Get ranked leaderboard for an exam")
	public PageResponse<LeaderBoardEntryResponse> getLeaderBoard(
			@PathVariable UUID examId,
			@PageableDefault(size = 20) Pageable pageable
	) {
		return examAttemptService.getLeaderBoard(examId, pageable);
	}
}
