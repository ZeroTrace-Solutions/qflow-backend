package tech.ztsolutions.qflow.security;

import java.io.IOException;
import java.time.Instant;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

	public static final String API_KEY_HEADER = "X-API-Key";

	private final ApiKeyService apiKeyService;

	@Override
	protected void doFilterInternal(
			@NonNull HttpServletRequest request,
			@NonNull HttpServletResponse response,
			@NonNull FilterChain filterChain
	) throws ServletException, IOException {
		String apiKey = request.getHeader(API_KEY_HEADER);

		if (apiKey != null && !apiKey.isBlank()
				&& SecurityContextHolder.getContext().getAuthentication() == null) {
			var teacherOpt = apiKeyService.authenticate(apiKey);
			if (teacherOpt.isEmpty()) {
				writeUnauthorized(request, response, "Invalid or expired API key");
				return;
			}
			AuthenticatedTeacher teacher = teacherOpt.get();
			var auth = new UsernamePasswordAuthenticationToken(teacher, null, teacher.authorities());
			auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
			SecurityContextHolder.getContext().setAuthentication(auth);
		}

		filterChain.doFilter(request, response);
	}

	private void writeUnauthorized(HttpServletRequest request, HttpServletResponse response, String message)
			throws IOException {
		response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		String body = String.format(
				"{\"timestamp\":\"%s\",\"status\":401,\"error\":\"Unauthorized\",\"message\":\"%s\",\"path\":\"%s\",\"fieldErrors\":[]}",
				Instant.now(),
				message,
				request.getRequestURI()
		);
		response.getWriter().write(body);
	}
}
