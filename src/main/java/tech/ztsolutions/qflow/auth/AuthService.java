package tech.ztsolutions.qflow.auth;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.ztsolutions.qflow.auth.dto.AuthResponse;
import tech.ztsolutions.qflow.auth.dto.AuthUserResponse;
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

@Service
@RequiredArgsConstructor
public class AuthService {

	private static final Duration TOKEN_TTL = Duration.ofHours(24);
	private static final List<String> TUTOR_ROLES = List.of("ROLE_TEACHER", "ROLE_TUTOR");
	private static final List<String> STUDENT_ROLES = List.of("ROLE_STUDENT");

	private final UserRepository userRepository;
	private final TutorRepository tutorRepository;
	private final StudentRepository studentRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;

	@Transactional
	public AuthResponse register(RegisterRequest request) {
		String email = (request.email() != null && !request.email().isBlank())
				? request.email().trim().toLowerCase()
				: null;
		String username = request.username().trim();

		if (request.role() == AccountRole.TUTOR && email == null) {
			throw new IllegalArgumentException("Email is required for tutor accounts");
		}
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

		List<String> roles;
		String name = request.name().trim();

		if (request.role() == AccountRole.TUTOR) {
			Tutor tutor = new Tutor();
			tutor.setUser(savedUser);
			tutor.setName(name);
			tutor.setDob(request.dob());
			tutorRepository.save(tutor);
			roles = TUTOR_ROLES;
		} else {
			Student student = new Student();
			student.setUser(savedUser);
			student.setName(name);
			student.setDob(request.dob());
			studentRepository.save(student);
			roles = STUDENT_ROLES;
		}

		String token = jwtService.generateToken(savedUser.getId(), savedUser.getEmail(), roles, TOKEN_TTL);
		return AuthResponse.bearer(token, TOKEN_TTL.toSeconds(),
				new AuthUserResponse(savedUser.getId(), savedUser.getUsername(), savedUser.getEmail(), name, roles));
	}

	@Transactional(readOnly = true)
	public AuthResponse login(LoginRequest request) {
		User user;
		if (request.email() != null && !request.email().isBlank()) {
			String email = request.email().trim().toLowerCase();
			user = userRepository.findByEmail(email)
					.filter(u -> u.getDeletedAt() == null)
					.orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
		} else if (request.username() != null && !request.username().isBlank()) {
			String username = request.username().trim();
			user = userRepository.findByUsername(username)
					.filter(u -> u.getDeletedAt() == null)
					.orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
		} else {
			throw new IllegalArgumentException("Either email or username is required");
		}

		if (!passwordEncoder.matches(request.password(), user.getPassword())) {
			throw new BadCredentialsException("Invalid credentials");
		}

		AuthUserResponse profile = buildProfile(user);
		String token = jwtService.generateToken(user.getId(), user.getEmail(), profile.roles(), TOKEN_TTL);
		return AuthResponse.bearer(token, TOKEN_TTL.toSeconds(), profile);
	}

	@Transactional(readOnly = true)
	public AuthUserResponse getCurrentUser(UUID userId) {
		User user = userRepository.findById(userId)
				.filter(u -> u.getDeletedAt() == null)
				.orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));
		return buildProfile(user);
	}

	private AuthUserResponse buildProfile(User user) {
		var tutor = tutorRepository.findById(user.getId());
		if (tutor.isPresent()) {
			return new AuthUserResponse(
					user.getId(),
					user.getUsername(),
					user.getEmail(),
					tutor.get().getName(),
					TUTOR_ROLES
			);
		}
		var student = studentRepository.findById(user.getId());
		if (student.isPresent()) {
			return new AuthUserResponse(
					user.getId(),
					user.getUsername(),
					user.getEmail(),
					student.get().getName(),
					STUDENT_ROLES
			);
		}
		return new AuthUserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getUsername(), List.of());
	}
}
