package tech.ztsolutions.qflow.image;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import tech.ztsolutions.qflow.image.dto.ImageResponse;

@RestController
@RequestMapping("/api/v1/images")
@RequiredArgsConstructor
@Tag(name = "Images", description = "Upload, retrieve, and delete images backed by Cloudinary")
public class ImageController {

	private final ImageService imageService;

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Upload an image (JPEG, PNG, WebP, GIF; max 5 MB)")
	public ImageResponse upload(@RequestParam("file") MultipartFile file) {
		return imageService.upload(file);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Get image metadata by ID")
	public ImageResponse getById(@PathVariable UUID id) {
		return imageService.getById(id);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Delete an image and clean up remote storage")
	public void delete(@PathVariable UUID id) {
		imageService.delete(id);
	}
}
