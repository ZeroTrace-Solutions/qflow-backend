package tech.ztsolutions.qflow.image;

import java.util.UUID;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Safe dev/test fallback used when Cloudinary credentials are not configured.
 */
@Slf4j
@Component
public class LocalNoopStorageProvider implements ImageStorageProvider {

	@Override
	public StoredImage upload(String filename, String contentType, byte[] bytes) {
		String storageKey = "local/" + UUID.randomUUID();
		String imageUrl = "https://local.qflow.invalid/" + storageKey;
		log.warn("Cloudinary not configured — using LocalNoopStorageProvider for filename={} ({} bytes)",
				filename, bytes.length);
		return new StoredImage(imageUrl, storageKey);
	}

	@Override
	public void delete(String storageKey) {
		log.debug("LocalNoopStorageProvider skipping delete for key={}", storageKey);
	}
}
