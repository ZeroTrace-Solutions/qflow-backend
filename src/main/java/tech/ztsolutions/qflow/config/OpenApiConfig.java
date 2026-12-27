package tech.ztsolutions.qflow.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tech.ztsolutions.qflow.security.ApiKeyAuthenticationFilter;

@Configuration
public class OpenApiConfig {

	private static final String BEARER_SCHEME = "bearerAuth";
	private static final String API_KEY_SCHEME = "apiKeyAuth";

	@Bean
	public OpenAPI qflowOpenAPI() {
		return new OpenAPI()
				.info(new Info()
						.title("QFlow API")
						.description("Backend API for QFlow (supports JWT Bearer and X-API-Key authentication)")
						.version("v1"))
				.addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME))
				.addSecurityItem(new SecurityRequirement().addList(API_KEY_SCHEME))
				.components(new Components()
						.addSecuritySchemes(BEARER_SCHEME, new SecurityScheme()
								.name(BEARER_SCHEME)
								.type(SecurityScheme.Type.HTTP)
								.scheme("bearer")
								.bearerFormat("JWT"))
						.addSecuritySchemes(API_KEY_SCHEME, new SecurityScheme()
								.name(ApiKeyAuthenticationFilter.API_KEY_HEADER)
								.type(SecurityScheme.Type.APIKEY)
								.in(SecurityScheme.In.HEADER)));
	}
}
