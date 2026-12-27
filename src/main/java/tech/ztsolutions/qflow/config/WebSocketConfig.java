package tech.ztsolutions.qflow.config;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import tech.ztsolutions.qflow.security.WebSocketAuthChannelInterceptor;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

	private static final List<String> DEFAULT_ALLOWED_ORIGINS = List.of(
			"http://localhost:3000",
			"https://qflow.ztsolutions.tech"
	);

	private final AppProperties appProperties;
	private final WebSocketAuthChannelInterceptor authChannelInterceptor;

	@Override
	public void registerStompEndpoints(StompEndpointRegistry registry) {
		List<String> configured = appProperties.cors().allowedOrigins().stream()
				.map(String::trim)
				.filter(origin -> !origin.isEmpty())
				.toList();

		String[] origins = (configured.isEmpty() ? DEFAULT_ALLOWED_ORIGINS : configured)
				.toArray(String[]::new);

		registry.addEndpoint("/ws")
				.setAllowedOrigins(origins);
	}

	@Override
	public void configureMessageBroker(MessageBrokerRegistry registry) {
		registry.enableSimpleBroker("/topic", "/queue");
		registry.setApplicationDestinationPrefixes("/app");
		registry.setUserDestinationPrefix("/user");
	}

	@Override
	public void configureClientInboundChannel(ChannelRegistration registration) {
		registration.interceptors(authChannelInterceptor);
	}
}
