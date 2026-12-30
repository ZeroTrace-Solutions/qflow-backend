package tech.ztsolutions.qflow.image;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tech.ztsolutions.qflow.config.AppProperties;

@Slf4j
@Component
public class CloudinaryStorageProvider implements ImageStorageProvider {

	private static final String UPLOAD_URL_TEMPLATE = "https://api.cloudinary.com/v1_1/%s/image/upload";
	private static final String DESTROY_URL_TEMPLATE = "https://api.cloudinary.com/v1_1/%s/image/destroy";

	private final AppProperties.Cloudinary config;
	private final HttpClient httpClient;

	public CloudinaryStorageProvider(AppProperties appProperties) {
		this.config = appProperties.cloudinary();
		this.httpClient = HttpClient.newHttpClient();
	}

	public boolean isConfigured() {
		return config.isConfigured();
	}

	@Override
	public StoredImage upload(String filename, String contentType, byte[] bytes) {
		if (!isConfigured()) {
			throw new IllegalStateException("Cloudinary is not configured");
		}
		try {
			long timestamp = Instant.now().getEpochSecond();
			String folder = config.uploadFolder();
			String publicId = UUID.randomUUID().toString();
			String signature = sign("folder=" + folder + "&public_id=" + publicId + "&timestamp=" + timestamp);

			String boundary = "----QFlowBoundary" + UUID.randomUUID().toString().replace("-", "");
			byte[] body = buildUploadBody(boundary, filename, contentType, bytes, folder, publicId, timestamp, signature);

			HttpRequest request = HttpRequest.newBuilder()
					.uri(URI.create(String.format(UPLOAD_URL_TEMPLATE, config.cloudName())))
					.header("Content-Type", "multipart/form-data; boundary=" + boundary)
					.POST(HttpRequest.BodyPublishers.ofByteArray(body))
					.build();

			HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() < 200 || response.statusCode() >= 300) {
				log.error("Cloudinary upload failed with status {}: {}", response.statusCode(), response.body());
				throw new IllegalStateException("Image upload failed with status " + response.statusCode());
			}

			String secureUrl = extractJsonString(response.body(), "secure_url");
			String returnedPublicId = extractJsonString(response.body(), "public_id");
			if (secureUrl == null || secureUrl.isBlank()) {
				throw new IllegalStateException("Cloudinary upload response missing secure_url");
			}
			return new StoredImage(secureUrl, returnedPublicId != null ? returnedPublicId : folder + "/" + publicId);
		} catch (IOException | InterruptedException ex) {
			if (ex instanceof InterruptedException) {
				Thread.currentThread().interrupt();
			}
			throw new IllegalStateException("Failed to upload image to Cloudinary", ex);
		}
	}

	@Override
	public void delete(String storageKey) {
		if (!isConfigured() || storageKey == null || storageKey.isBlank()) {
			return;
		}
		try {
			long timestamp = Instant.now().getEpochSecond();
			String signature = sign("public_id=" + storageKey + "&timestamp=" + timestamp);
			String formBody = "public_id=" + urlEncode(storageKey)
					+ "&api_key=" + urlEncode(config.apiKey())
					+ "&timestamp=" + timestamp
					+ "&signature=" + urlEncode(signature);

			HttpRequest request = HttpRequest.newBuilder()
					.uri(URI.create(String.format(DESTROY_URL_TEMPLATE, config.cloudName())))
					.header("Content-Type", "application/x-www-form-urlencoded")
					.POST(HttpRequest.BodyPublishers.ofString(formBody))
					.build();

			HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() < 200 || response.statusCode() >= 300) {
				log.warn("Cloudinary delete returned status {} for key={}: {}",
						response.statusCode(), storageKey, response.body());
			}
		} catch (IOException | InterruptedException ex) {
			if (ex instanceof InterruptedException) {
				Thread.currentThread().interrupt();
			}
			log.warn("Failed to delete image key={} from Cloudinary: {}", storageKey, ex.getMessage());
		}
	}

	private String sign(String paramsToSign) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-1");
			byte[] hash = digest.digest((paramsToSign + config.apiSecret()).getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash);
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-1 algorithm unavailable", ex);
		}
	}

	private byte[] buildUploadBody(
			String boundary,
			String filename,
			String contentType,
			byte[] fileBytes,
			String folder,
			String publicId,
			long timestamp,
			String signature
	) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		appendField(out, boundary, "api_key", config.apiKey());
		appendField(out, boundary, "timestamp", String.valueOf(timestamp));
		appendField(out, boundary, "folder", folder);
		appendField(out, boundary, "public_id", publicId);
		appendField(out, boundary, "signature", signature);

		out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
		out.write(("Content-Disposition: form-data; name=\"file\"; filename=\"" + safeFilename(filename) + "\"\r\n")
				.getBytes(StandardCharsets.UTF_8));
		out.write(("Content-Type: " + contentType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
		out.write(fileBytes);
		out.write("\r\n".getBytes(StandardCharsets.UTF_8));
		out.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
		return out.toByteArray();
	}

	private void appendField(ByteArrayOutputStream out, String boundary, String name, String value)
			throws IOException {
		out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
		out.write(("Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n").getBytes(StandardCharsets.UTF_8));
		out.write((value + "\r\n").getBytes(StandardCharsets.UTF_8));
	}

	private String extractJsonString(String json, String fieldName) {
		Pattern pattern = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
		Matcher matcher = pattern.matcher(json);
		if (!matcher.find()) {
			return null;
		}
		return matcher.group(1).replace("\\/", "/").replace("\\\"", "\"");
	}

	private String safeFilename(String filename) {
		if (filename == null || filename.isBlank()) {
			return "image";
		}
		return filename.replace("\"", "_").replace("\r", "_").replace("\n", "_");
	}

	private String urlEncode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}
}
