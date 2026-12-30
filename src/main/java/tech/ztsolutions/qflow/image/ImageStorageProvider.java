package tech.ztsolutions.qflow.image;

public interface ImageStorageProvider {

	StoredImage upload(String filename, String contentType, byte[] bytes);

	void delete(String storageKey);

	record StoredImage(String imageUrl, String storageKey) {
	}
}
