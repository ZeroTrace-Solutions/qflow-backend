package tech.ztsolutions.qflow.common.dto;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(
		Instant timestamp,
		int status,
		String error,
		String message,
		String path,
		List<FieldErrorDetail> fieldErrors
) {

	public ErrorResponse {
		if (timestamp == null) {
			timestamp = Instant.now();
		}
		if (fieldErrors == null) {
			fieldErrors = List.of();
		}
	}

	public static ErrorResponse of(int status, String error, String message, String path) {
		return new ErrorResponse(Instant.now(), status, error, message, path, List.of());
	}

	public static ErrorResponse of(int status, String error, String message, String path,
			List<FieldErrorDetail> fieldErrors) {
		return new ErrorResponse(Instant.now(), status, error, message, path, fieldErrors);
	}

	public record FieldErrorDetail(
			String field,
			String message
	) {
	}
}
