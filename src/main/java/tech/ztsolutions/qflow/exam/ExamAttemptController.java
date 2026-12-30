package tech.ztsolutions.qflow.exam;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tech.ztsolutions.qflow.exam.dto.AnswerResponse;
import tech.ztsolutions.qflow.exam.dto.AttemptResponse;
import tech.ztsolutions.qflow.exam.dto.SaveAnswerRequest;
import tech.ztsolutions.qflow.exam.dto.StartAttemptRequest;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Exam Attempts", description = "Start attempts, save answers, submit and grade exams")
public class ExamAttemptController {

	private final ExamAttemptService examAttemptService;

	@PostMapping("/exams/{examId}/attempts")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Start (or resume) an exam attempt for a student")
	public AttemptResponse startAttempt(
			@PathVariable UUID examId,
			@Valid @RequestBody StartAttemptRequest request
	) {
		return examAttemptService.startAttempt(examId, request.studentId());
	}

	@GetMapping("/exams/{examId}/attempts")
	@Operation(summary = "List attempts for a student on an exam")
	public List<AttemptResponse> listAttempts(
			@PathVariable UUID examId,
			@RequestParam UUID studentId
	) {
		return examAttemptService.getStudentAttempts(examId, studentId);
	}

	@PutMapping("/attempts/{attemptId}/answers")
	@Operation(summary = "Save or update an answer in an in-progress attempt")
	public AnswerResponse saveAnswer(
			@PathVariable UUID attemptId,
			@RequestParam UUID studentId,
			@Valid @RequestBody SaveAnswerRequest request
	) {
		return examAttemptService.saveAnswer(attemptId, studentId, request);
	}

	@PostMapping("/attempts/{attemptId}/submit")
	@Operation(summary = "Submit and grade an in-progress exam attempt, updating the leaderboard")
	public AttemptResponse submitAttempt(
			@PathVariable UUID attemptId,
			@RequestParam UUID studentId
	) {
		return examAttemptService.submitAttempt(attemptId, studentId);
	}
}
