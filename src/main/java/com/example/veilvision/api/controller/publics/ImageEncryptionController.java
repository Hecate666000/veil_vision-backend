package com.example.veilvision.api.controller.publics;

import com.example.veilvision.model.dto.ImageEncryptionResponse;
import com.example.veilvision.model.dto.ImageDecryptionResponse;
import com.example.veilvision.model.dto.ImageCapacityResponse;
import com.example.veilvision.service.ImageEncryptionService;
import com.example.veilvision.util.LoggingUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Base64;


@RestController
@RequestMapping("/api/public/image-encryption")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Image Steganography", description = "Hide and extract text from images")
public class ImageEncryptionController {

    private final ImageEncryptionService imageEncryptionService;

    @PostMapping(value = "/hide-text", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Hide text in an image",
            description = "Upload an image and text to hide. Returns base64 encoded image with hidden text.")
    public ResponseEntity<ImageEncryptionResponse> hideTextInImage(
            @Parameter(description = "Image file to hide text in", required = true)
            @RequestParam("image") MultipartFile imageFile,

            @Parameter(description = "Text to hide in the image", required = true)
            @RequestParam("text") String text) {

        String correlationId = LoggingUtil.generateCorrelationId();
        LoggingUtil.setCorrelationId(correlationId);

        try {
            log.info("Received request to hide text in image. Image: {}, Text length: {}",
                    imageFile.getOriginalFilename(), text.length());

            ImageEncryptionResponse response = imageEncryptionService.hideTextInImage(imageFile, text);

            if (response.isSuccess()) {
                LoggingUtil.logApiCall("POST", "/api/public/image-encryption/hide-text",
                        "SUCCESS", System.currentTimeMillis());
                return ResponseEntity.ok(response);
            } else {
                LoggingUtil.logApiCall("POST", "/api/public/image-encryption/hide-text",
                        "FAILED", System.currentTimeMillis());
                return ResponseEntity.badRequest().body(response);
            }

        } catch (Exception e) {
            log.error("Error processing hide text request: {}", e.getMessage(), e);

            ImageEncryptionResponse errorResponse = new ImageEncryptionResponse();
            errorResponse.setSuccess(false);
            errorResponse.setMessage("Internal server error: " + e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);

        } finally {
            LoggingUtil.clearCorrelationId();
        }
    }


    @PostMapping(value = "/extract-text", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Extract text from an image",
            description = "Upload an image with hidden text to extract the hidden message.")
    public ResponseEntity<ImageDecryptionResponse> extractTextFromImage(
            @Parameter(description = "Image file with hidden text", required = true)
            @RequestParam("image") MultipartFile imageFile) {

        String correlationId = LoggingUtil.generateCorrelationId();
        LoggingUtil.setCorrelationId(correlationId);

        try {
            log.info("Received request to extract text from image: {}",
                    imageFile.getOriginalFilename());

            ImageDecryptionResponse response = imageEncryptionService.extractTextFromImage(imageFile);

            if (response.isSuccess()) {
                LoggingUtil.logApiCall("POST", "/api/public/image-encryption/extract-text",
                        "SUCCESS", System.currentTimeMillis());
                return ResponseEntity.ok(response);
            } else {
                LoggingUtil.logApiCall("POST", "/api/public/image-encryption/extract-text",
                        "FAILED", System.currentTimeMillis());
                return ResponseEntity.badRequest().body(response);
            }

        } catch (Exception e) {
            log.error("Error processing extract text request: {}", e.getMessage(), e);

            ImageDecryptionResponse errorResponse = new ImageDecryptionResponse();
            errorResponse.setSuccess(false);
            errorResponse.setMessage("Internal server error: " + e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);

        } finally {
            LoggingUtil.clearCorrelationId();
        }
    }

    @PostMapping(value = "/download-encrypted-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Download encrypted image",
            description = "Hide text in image and return it as downloadable file")
    public ResponseEntity<byte[]> downloadEncryptedImage(
            @Parameter(description = "Image file to hide text in", required = true)
            @RequestParam("image") MultipartFile imageFile,

            @Parameter(description = "Text to hide in the image", required = true)
            @RequestParam("text") String text) {

        String correlationId = LoggingUtil.generateCorrelationId();
        LoggingUtil.setCorrelationId(correlationId);

        try {
            log.info("Download request for encrypted image. Image: {}, Text length: {}",
                    imageFile.getOriginalFilename(), text.length());

            ImageEncryptionResponse response = imageEncryptionService.hideTextInImage(imageFile, text);

            if (!response.isSuccess()) {
                return ResponseEntity.badRequest().body(null);
            }

            byte[] imageBytes = Base64.getDecoder().decode(response.getEncryptedImageBase64());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.IMAGE_PNG);
            String filename = "encrypted_" +
                    (imageFile.getOriginalFilename() != null ? imageFile.getOriginalFilename() : "image.png");
            headers.setContentDispositionFormData("attachment", filename);
            headers.setContentLength(imageBytes.length);

            LoggingUtil.logApiCall("POST", "/api/public/image-encryption/download-encrypted-image",
                    "SUCCESS", System.currentTimeMillis());

            return new ResponseEntity<>(imageBytes, headers, HttpStatus.OK);

        } catch (Exception e) {
            log.error("Error generating downloadable encrypted image: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);

        } finally {
            LoggingUtil.clearCorrelationId();
        }
    }

    @PostMapping(value = "/check-capacity", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Check if image can hide text",
            description = "Check if the image has enough capacity to hide the given text")
    public ResponseEntity<ImageCapacityResponse> checkImageCapacity(
            @Parameter(description = "Image file to check", required = true)
            @RequestParam("image") MultipartFile imageFile,

            @Parameter(description = "Text to check capacity for", required = true)
            @RequestParam("text") String text) {

        String correlationId = LoggingUtil.generateCorrelationId();
        LoggingUtil.setCorrelationId(correlationId);

        try {
            log.info("Checking capacity for image: {}, Text length: {}",
                    imageFile.getOriginalFilename(), text.length());

            ImageCapacityResponse response = imageEncryptionService.checkImageCapacity(imageFile, text);

            LoggingUtil.logApiCall("POST", "/api/public/image-encryption/check-capacity",
                    "SUCCESS", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error checking image capacity: {}", e.getMessage(), e);

            ImageCapacityResponse errorResponse = new ImageCapacityResponse(
                    false,
                    "Error checking capacity: " + e.getMessage(),
                    text.length(),
                    0,
                    "unknown"
            );

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);

        } finally {
            LoggingUtil.clearCorrelationId();
        }
    }

    @GetMapping("/test")
    @Operation(summary = "Test endpoint", description = "Test if the image encryption service is working")
    public ResponseEntity<String> test() {
        return ResponseEntity.ok("Image encryption service is working!");
    }
}