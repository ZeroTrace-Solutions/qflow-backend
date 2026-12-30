package tech.ztsolutions.qflow.image;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import tech.ztsolutions.qflow.domain.entity.Image;
import tech.ztsolutions.qflow.domain.repository.ImageRepository;
import tech.ztsolutions.qflow.image.dto.ImageResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImageServiceTest {

	@Mock
	private ImageRepository imageRepository;
	@Mock
	private CloudinaryStorageProvider cloudinaryStorageProvider;

	private ImageService imageService;

	@BeforeEach
	void setUp() {
		imageService = new ImageService(imageRepository, cloudinaryStorageProvider, new LocalNoopStorageProvider());
	}

	@Test
	void uploadFallsBackToLocalProviderWhenCloudinaryNotConfigured() {
		when(cloudinaryStorageProvider.isConfigured()).thenReturn(false);
		when(imageRepository.save(any(Image.class))).thenAnswer(inv -> {
			Image img = inv.getArgument(0);
			img.setId(UUID.randomUUID());
			return img;
		});

		var file = new MockMultipartFile("file", "diagram.png", "image/png", new byte[]{1, 2, 3});
		ImageResponse response = imageService.upload(file);

		assertThat(response.id()).isNotNull();
		assertThat(response.storageKey()).startsWith("local/");
		assertThat(response.imageUrl()).startsWith("https://local.qflow.invalid/local/");
		verify(imageRepository).save(any(Image.class));
	}

	@Test
	void uploadRejectsUnsupportedMimeType() {
		var file = new MockMultipartFile("file", "doc.pdf", "application/pdf", new byte[]{1, 2, 3});

		assertThatThrownBy(() -> imageService.upload(file))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("Unsupported image content type");
	}

	@Test
	void uploadRejectsOversizedFile() {
		byte[] tooLarge = new byte[(int) ImageService.MAX_FILE_SIZE_BYTES + 1];
		var file = new MockMultipartFile("file", "huge.jpg", "image/jpeg", tooLarge);

		assertThatThrownBy(() -> imageService.upload(file))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("5 MB");
	}
}
