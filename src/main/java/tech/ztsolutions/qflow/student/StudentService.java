package tech.ztsolutions.qflow.student;

import java.util.UUID;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.ztsolutions.qflow.common.dto.PageResponse;
import tech.ztsolutions.qflow.domain.entity.Student;
import tech.ztsolutions.qflow.domain.entity.Tutor;
import tech.ztsolutions.qflow.domain.entity.User;
import tech.ztsolutions.qflow.domain.repository.StudentRepository;
import tech.ztsolutions.qflow.domain.repository.TutorRepository;
import tech.ztsolutions.qflow.domain.repository.UserRepository;
import tech.ztsolutions.qflow.student.dto.CreateStudentRequest;
import tech.ztsolutions.qflow.student.dto.StudentResponse;

@Service
@RequiredArgsConstructor
public class StudentService {

	private final UserRepository userRepository;
	private final TutorRepository tutorRepository;
	private final StudentRepository studentRepository;
	private final PasswordEncoder passwordEncoder;

	@Transactional
	public StudentResponse createStudent(UUID tutorId, CreateStudentRequest request) {
		Tutor tutor = tutorRepository.findById(tutorId)
				.orElseThrow(() -> new EntityNotFoundException("Tutor not found: " + tutorId));

		String email = (request.email() != null && !request.email().isBlank())
				? request.email().trim().toLowerCase()
				: null;
		String username = request.username().trim();

		if (email != null && userRepository.findByEmail(email).isPresent()) {
			throw new IllegalStateException("Email is already registered");
		}
		if (userRepository.findByUsername(username).isPresent()) {
			throw new IllegalStateException("Username is already taken");
		}

		User user = new User();
		user.setUsername(username);
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode(request.password()));
		User savedUser = userRepository.save(user);

		Student student = new Student();
		student.setUser(savedUser);
		student.setName(request.name().trim());
		student.setDob(request.dob());
		student.setCreatedBy(tutor);

		Student savedStudent = studentRepository.save(student);
		return StudentResponse.from(savedStudent);
	}

	@Transactional(readOnly = true)
	public PageResponse<StudentResponse> listStudentsByTutor(UUID tutorId, Pageable pageable) {
		var page = studentRepository.findAllByCreatedByUserId(tutorId, pageable)
				.map(StudentResponse::from);
		return PageResponse.from(page);
	}
}
