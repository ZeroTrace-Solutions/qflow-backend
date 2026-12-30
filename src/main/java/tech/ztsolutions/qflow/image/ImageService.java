package tech.ztsolutions.qflow.image;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tech.ztsolutions.qflow.domain.entity.Image;
import tech.ztsolutions.qflow.domain.repository.ImageRepository;
import tech.ztsolutions.qflow.image.dto.ImageResponse;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImageService {

	public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB
	public static final Set<String> ALLOWED_MIME_TYPES = Set.of(
			"image/jpeg",
			"image/png",
			"image/webp",
			"image/gif"
	);

	private final ImageRepository imageRepository;
	private final CloudinaryStorageProvider cloudinaryStorageProvider;
	private final LocalNoopStorageProvider localNoopStorageProvider;

	@Transactional
	public ImageResponse upload(MultipartFile file) {
		validateFile(file);

		String contentType = file.getContentType();
		byte[] bytes;
		try {
			bytes = file.getBytes();
		} catch (IOException ex) {
			throw new IllegalArgumentException("Unable to read uploaded file", ex);
		}

		ImageStorageProvider provider = resolveProvider();
		ImageStorageProvider.StoredImage stored = provider.upload(file.getOriginalFilename(), contentType, bytes);

		try {
			Image entity = new Image();
			entity.setImageUrl(stored.imageUrl());
			entity.setStorageKey(stored.storageKey());
			Image saved = imageRepository.save(entity);
			return ImageResponse.from(saved);
		} catch (RuntimeException ex) {
			log.error("DB save failed after image upload — cleaning up storageKey={}", stored.storageKey(), ex);
			safeDelete(provider, stored.storageKey());
			throw ex;
		}
	}

	@Transactional(readOnly = true)
	public ImageResponse getById(UUID id) {
		return ImageResponse.from(getEntityById(id));
	}

	@Transactional(readOnly = true)
	public Image getEntityById(UUID id) {
		return imageRepository.findById(id)
				.orElseThrow(() -> new EntityNotFoundException("Image not found: " + id));
	}

	@Transactional
	public void delete(UUID id) {
		Image image = getEntityById(id);
		String storageKey = image.getStorageKey();
		imageRepository.delete(image);
		safeDelete(resolveProvider(), storageKey);
	}

	private void validateFile(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new IllegalArgumentException("Image file must not be empty");
		}
		if (file.getSize() > MAX_FILE_SIZE_BYTES) {
			throw new IllegalArgumentException("Image file size exceeds the 5 MB limit");
		}
		String contentType = file.getContentType();
		if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase())) {
			throw new IllegalArgumentException("Unsupported image content type: " + contentType
					+ ". Allowed types: " + ALLOWED_MIME_TYPES);
		}
	}

	private ImageStorageProvider resolveProvider() {
		return cloudinaryStorageProvider.isConfigured() ? cloudinaryStorageProvider : localNoopStorageProvider;
	}

	private void safeDelete(ImageStorageProvider provider, String storageKey) {
		if (storageKey == null || storageKey.isBlank()) {
			return;
		}
		try {
			provider.delete(storageKey);
		} catch (RuntimeException ex) {
			log.warn("Failed to clean up storageKey={}: {}", storageKey, ex.getMessage());
		}
	}
}
