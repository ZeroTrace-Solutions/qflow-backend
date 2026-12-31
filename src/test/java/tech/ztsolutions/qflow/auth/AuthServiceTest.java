package tech.ztsolutions.qflow.auth;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import tech.ztsolutions.qflow.auth.dto.AuthResponse;
import tech.ztsolutions.qflow.auth.dto.LoginRequest;
import tech.ztsolutions.qflow.auth.dto.RegisterRequest;
import tech.ztsolutions.qflow.auth.dto.RegisterRequest.AccountRole;
import tech.ztsolutions.qflow.domain.entity.Student;
import tech.ztsolutions.qflow.domain.entity.Tutor;
import tech.ztsolutions.qflow.domain.entity.User;
import tech.ztsolutions.qflow.domain.repository.StudentRepository;
import tech.ztsolutions.qflow.domain.repository.TutorRepository;
import tech.ztsolutions.qflow.domain.repository.UserRepository;
import tech.ztsolutions.qflow.security.JwtService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	@Mock
	private UserRepository userRepository;
	@Mock
	private TutorRepository tutorRepository;
	@Mock
	private StudentRepository studentRepository;
	@Mock
	private PasswordEncoder passwordEncoder;
	@Mock
	private JwtService jwtService;

	private AuthService authService;

	@BeforeEach
	void setUp() {
		authService = new AuthService(userRepository, tutorRepository, studentRepository, passwordEncoder, jwtService);
	}

	@Test
	void registerTutorCreatesUserAndTutorAndReturnsJwt() {
		UUID userId = UUID.randomUUID();
		var req = new RegisterRequest("prof_ada", "Ada@Example.com", "StrongPass1!", "Ada Lovelace", null, AccountRole.TUTOR);

		when(userRepository.findByEmail("ada@example.com")).thenReturn(Optional.empty());
		when(userRepository.findByUsername("prof_ada")).thenReturn(Optional.empty());
		when(passwordEncoder.encode("StrongPass1!")).thenReturn("hashed-pw");
		when(userRepository.save(any(User.class))).thenAnswer(inv -> {
			User u = inv.getArgument(0);
			u.setId(userId);
			return u;
		});
		when(jwtService.generateToken(eq(userId), eq("ada@example.com"), eq(List.of("ROLE_TEACHER", "ROLE_TUTOR")), any(Duration.class)))
				.thenReturn("jwt-token");

		AuthResponse response = authService.register(req);

		assertThat(response.accessToken()).isEqualTo("jwt-token");
		assertThat(response.tokenType()).isEqualTo("Bearer");
		assertThat(response.user().roles()).containsExactly("ROLE_TEACHER", "ROLE_TUTOR");
		verify(tutorRepository).save(any(Tutor.class));
	}

	@Test
	void registerRejectsDuplicateEmail() {
		var req = new RegisterRequest("bob", "bob@example.com", "StrongPass1!", "Bob", null, AccountRole.STUDENT);
		when(userRepository.findByEmail("bob@example.com")).thenReturn(Optional.of(new User()));

		assertThatThrownBy(() -> authService.register(req))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("Email");
	}

	@Test
	void loginStudentSucceedsWithValidCredentials() {
		UUID userId = UUID.randomUUID();
		User user = new User();
		user.setId(userId);
		user.setUsername("grace");
		user.setEmail("grace@example.com");
		user.setPassword("hashed-pw");

		Student student = new Student();
		student.setUserId(userId);
		student.setUser(user);
		student.setName("Grace Hopper");

		when(userRepository.findByEmail("grace@example.com")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("StrongPass1!", "hashed-pw")).thenReturn(true);
		when(tutorRepository.findById(userId)).thenReturn(Optional.empty());
		when(studentRepository.findById(userId)).thenReturn(Optional.of(student));
		when(jwtService.generateToken(eq(userId), eq("grace@example.com"), eq(List.of("ROLE_STUDENT")), any(Duration.class)))
				.thenReturn("student-jwt");

		AuthResponse response = authService.login(new LoginRequest("grace@example.com", null, "StrongPass1!"));

		assertThat(response.accessToken()).isEqualTo("student-jwt");
		assertThat(response.user().name()).isEqualTo("Grace Hopper");
		assertThat(response.user().roles()).containsExactly("ROLE_STUDENT");
	}

	@Test
	void loginStudentSucceedsWithUsername() {
		UUID userId = UUID.randomUUID();
		User user = new User();
		user.setId(userId);
		user.setUsername("grace");
		user.setEmail("grace@example.com");
		user.setPassword("hashed-pw");

		Student student = new Student();
		student.setUserId(userId);
		student.setUser(user);
		student.setName("Grace Hopper");

		when(userRepository.findByUsername("grace")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("StrongPass1!", "hashed-pw")).thenReturn(true);
		when(tutorRepository.findById(userId)).thenReturn(Optional.empty());
		when(studentRepository.findById(userId)).thenReturn(Optional.of(student));
		when(jwtService.generateToken(eq(userId), eq("grace@example.com"), eq(List.of("ROLE_STUDENT")), any(Duration.class)))
				.thenReturn("student-jwt");

		AuthResponse response = authService.login(new LoginRequest(null, "grace", "StrongPass1!"));

		assertThat(response.accessToken()).isEqualTo("student-jwt");
		assertThat(response.user().username()).isEqualTo("grace");
	}

	@Test
	void loginRejectsWhenNeitherEmailNorUsernameProvided() {
		assertThatThrownBy(() -> authService.login(new LoginRequest(null, "  ", "StrongPass1!")))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("email or username");
	}

	@Test
	void loginRejectsWrongPassword() {
		User user = new User();
		user.setId(UUID.randomUUID());
		user.setEmail("grace@example.com");
		user.setPassword("hashed-pw");

		when(userRepository.findByEmail("grace@example.com")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("WrongPass!", "hashed-pw")).thenReturn(false);

		assertThatThrownBy(() -> authService.login(new LoginRequest("grace@example.com", null, "WrongPass!")))
				.isInstanceOf(BadCredentialsException.class);
	}
}
