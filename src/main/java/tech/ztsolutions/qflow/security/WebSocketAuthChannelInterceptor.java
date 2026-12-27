package tech.ztsolutions.qflow.security;

import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

	private static final String BEARER_PREFIX = "Bearer ";
	private static final String JOIN_CODE_HEADER = "join_code";

	private final JwtService jwtService;
	private final ApiKeyService apiKeyService;

	@Override
	public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
		StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
		if (accessor == null || !StompCommand.CONNECT.equals(accessor.getCommand())) {
			return message;
		}

		// 1. Try teacher JWT authentication
		String authHeader = accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
		if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
			String token = authHeader.substring(BEARER_PREFIX.length()).trim();
			jwtService.parseAndValidate(token).ifPresent(teacher -> {
				var auth = new UsernamePasswordAuthenticationToken(teacher, null, teacher.authorities());
				accessor.setUser(auth);
			});
			return message;
		}

		// 2. Try teacher/agent X-API-Key authentication
		String apiKey = accessor.getFirstNativeHeader(ApiKeyAuthenticationFilter.API_KEY_HEADER);
		if (apiKey != null && !apiKey.isBlank()) {
			apiKeyService.authenticate(apiKey).ifPresent(teacher -> {
				var auth = new UsernamePasswordAuthenticationToken(teacher, null, teacher.authorities());
				accessor.setUser(auth);
			});
			return message;
		}

		// 3. Allow students connecting with a join_code
		String joinCode = accessor.getFirstNativeHeader(JOIN_CODE_HEADER);
		if (joinCode != null && !joinCode.isBlank()) {
			var studentAuth = new UsernamePasswordAuthenticationToken(
					"student:" + joinCode.trim(),
					null,
					List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
			);
			accessor.setUser(studentAuth);
			log.debug("WebSocket student connected with join_code={}", joinCode.trim());
		}

		return message;
	}
}
