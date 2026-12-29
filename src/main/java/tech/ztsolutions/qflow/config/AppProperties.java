package tech.ztsolutions.qflow.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
		Security security,
		Cors cors
) {

	public AppProperties {
		if (security == null) {
			security = new Security("", "");
		}
		if (cors == null) {
			cors = new Cors(List.of());
		}
	}

	public record Security(
			String jwtSecret,
			String apiKeyPepper
	) {
		public Security {
			if (jwtSecret == null) {
				jwtSecret = "";
			}
			if (apiKeyPepper == null) {
				apiKeyPepper = "";
			}
		}
	}

	public record Cors(
			List<String> allowedOrigins
	) {
		public Cors {
			if (allowedOrigins == null) {
				allowedOrigins = List.of();
			}
		}
	}
}

