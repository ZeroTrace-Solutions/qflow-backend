package tech.ztsolutions.qflow.student;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import tech.ztsolutions.qflow.domain.entity.Student;
import tech.ztsolutions.qflow.domain.entity.Tutor;
import tech.ztsolutions.qflow.domain.entity.User;
import tech.ztsolutions.qflow.domain.repository.StudentRepository;
import tech.ztsolutions.qflow.domain.repository.TutorRepository;
import tech.ztsolutions.qflow.domain.repository.UserRepository;
import tech.ztsolutions.qflow.student.dto.CreateStudentRequest;
import tech.ztsolutions.qflow.student.dto.StudentResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

	@Mock
	private UserRepository userRepository;
	@Mock
	private TutorRepository tutorRepository;
	@Mock
	private StudentRepository studentRepository;
	@Mock
	private PasswordEncoder passwordEncoder;

	private StudentService studentService;

	@BeforeEach
	void setUp() {
		studentService = new StudentService(userRepository, tutorRepository, studentRepository, passwordEncoder);
	}

	@Test
	void createStudentSetsCreatedByTutor() {
		UUID tutorId = UUID.randomUUID();
		UUID studentUserId = UUID.randomUUID();

		Tutor tutor = new Tutor();
		tutor.setUserId(tutorId);
		tutor.setName("Prof Ada");

		when(tutorRepository.findById(tutorId)).thenReturn(Optional.of(tutor));
		when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.empty());
		when(userRepository.findByUsername("stu_grace")).thenReturn(Optional.empty());
		when(passwordEncoder.encode("StrongPass1!")).thenReturn("hashed-pw");
		when(userRepository.save(any(User.class))).thenAnswer(inv -> {
			User u = inv.getArgument(0);
			u.setId(studentUserId);
			return u;
		});
		when(studentRepository.save(any(Student.class))).thenAnswer(inv -> {
			Student s = inv.getArgument(0);
			s.setUserId(studentUserId);
			return s;
		});

		var request = new CreateStudentRequest("stu_grace", "Student@Example.com", "StrongPass1!",
				"Grace Hopper", LocalDate.of(2005, 5, 10));

		StudentResponse response = studentService.createStudent(tutorId, request);

		ArgumentCaptor<Student> captor = ArgumentCaptor.forClass(Student.class);
		verify(studentRepository).save(captor.capture());
		assertThat(captor.getValue().getCreatedBy()).isEqualTo(tutor);
		assertThat(response.id()).isEqualTo(studentUserId);
		assertThat(response.email()).isEqualTo("student@example.com");
		assertThat(response.createdById()).isEqualTo(tutorId);
	}

	@Test
	void createStudentWithoutEmailSucceeds() {
		UUID tutorId = UUID.randomUUID();
		UUID studentUserId = UUID.randomUUID();

		Tutor tutor = new Tutor();
		tutor.setUserId(tutorId);

		when(tutorRepository.findById(tutorId)).thenReturn(Optional.of(tutor));
		when(userRepository.findByUsername("stu_noemail")).thenReturn(Optional.empty());
		when(passwordEncoder.encode("StrongPass1!")).thenReturn("hashed-pw");
		when(userRepository.save(any(User.class))).thenAnswer(inv -> {
			User u = inv.getArgument(0);
			u.setId(studentUserId);
			return u;
		});
		when(studentRepository.save(any(Student.class))).thenAnswer(inv -> {
			Student s = inv.getArgument(0);
			s.setUserId(studentUserId);
			return s;
		});

		var request = new CreateStudentRequest("stu_noemail", "  ", "StrongPass1!", "No Email Student", null);
		StudentResponse response = studentService.createStudent(tutorId, request);

		assertThat(response.email()).isNull();
		assertThat(response.username()).isEqualTo("stu_noemail");
		assertThat(response.createdById()).isEqualTo(tutorId);
	}

	@Test
	void createStudentRejectsDuplicateEmail() {
		UUID tutorId = UUID.randomUUID();
		when(tutorRepository.findById(tutorId)).thenReturn(Optional.of(new Tutor()));
		when(userRepository.findByEmail("dup@example.com")).thenReturn(Optional.of(new User()));

		var request = new CreateStudentRequest("stu_dup", "dup@example.com", "StrongPass1!", "Dup", null);

		assertThatThrownBy(() -> studentService.createStudent(tutorId, request))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("Email");
	}
}
