package tech.ztsolutions.qflow.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
		Security security,
		Cors cors,
		Cloudinary cloudinary
) {

	public AppProperties {
		if (security == null) {
			security = new Security("", "");
		}
		if (cors == null) {
			cors = new Cors(List.of());
		}
		if (cloudinary == null) {
			cloudinary = new Cloudinary("", "", "", "qflow");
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

	public record Cloudinary(
			String cloudName,
			String apiKey,
			String apiSecret,
			String uploadFolder
	) {
		public Cloudinary {
			if (cloudName == null) {
				cloudName = "";
			}
			if (apiKey == null) {
				apiKey = "";
			}
			if (apiSecret == null) {
				apiSecret = "";
			}
			if (uploadFolder == null || uploadFolder.isBlank()) {
				uploadFolder = "qflow";
			}
		}

		public boolean isConfigured() {
			return !cloudName.isBlank() && !apiKey.isBlank() && !apiSecret.isBlank();
		}
	}
}
