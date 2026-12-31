package tech.ztsolutions.qflow.student;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tech.ztsolutions.qflow.common.dto.PageResponse;
import tech.ztsolutions.qflow.security.AuthenticatedTeacher;
import tech.ztsolutions.qflow.student.dto.CreateStudentRequest;
import tech.ztsolutions.qflow.student.dto.StudentResponse;

@RestController
@RequestMapping("/api/v1/students")
@RequiredArgsConstructor
@Tag(name = "Students", description = "Tutor-managed student accounts")
public class StudentController {

	private final StudentService studentService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('TEACHER', 'TUTOR')")
	@Operation(summary = "Create a student account owned/created by the authenticated tutor (JWT or X-API-Key)")
	public StudentResponse create(
			@AuthenticationPrincipal AuthenticatedTeacher principal,
			@Valid @RequestBody CreateStudentRequest request
	) {
		return studentService.createStudent(principal.id(), request);
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('TEACHER', 'TUTOR')")
	@Operation(summary = "List students created by the authenticated tutor (paginated)")
	public PageResponse<StudentResponse> listMine(
			@AuthenticationPrincipal AuthenticatedTeacher principal,
			@PageableDefault(size = 20) Pageable pageable
	) {
		return studentService.listStudentsByTutor(principal.id(), pageable);
	}
}
