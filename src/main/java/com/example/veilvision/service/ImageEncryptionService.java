package com.example.veilvision.service;

import com.example.veilvision.model.dto.ImageEncryptionResponse;
import com.example.veilvision.model.dto.ImageDecryptionResponse;
import com.example.veilvision.model.dto.ImageCapacityResponse;
import com.example.veilvision.util.SteganographyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;


@Service
@RequiredArgsConstructor
@Slf4j
public class ImageEncryptionService {

    private final SteganographyUtil steganographyUtil;

    public ImageEncryptionResponse hideTextInImage(MultipartFile imageFile, String text) {
        try {
            log.info("Encoding text of length {} into image: {}",
                    text.length(), imageFile.getOriginalFilename());

            String encryptedImageBase64 = steganographyUtil.hideTextInImage(imageFile, text);

            ImageEncryptionResponse response = new ImageEncryptionResponse();
            response.setSuccess(true);
            response.setMessage("Text successfully hidden in image");
            response.setEncryptedImageBase64(encryptedImageBase64);
            response.setImageFormat("png");
            response.setOriginalTextLength(text.length());
            response.setHiddenTextLength(text.length());

            log.info("Encoding successful. Output size: ~{} bytes",
                    (encryptedImageBase64.length() * 3) / 4);

            return response;

        } catch (SteganographyUtil.SteganographyException e) {
            log.error("Steganography error: {}", e.getMessage());

            ImageEncryptionResponse response = new ImageEncryptionResponse();
            response.setSuccess(false);
            response.setMessage(e.getMessage());
            return response;

        } catch (Exception e) {
            log.error("Error hiding text: {}", e.getMessage(), e);

            ImageEncryptionResponse response = new ImageEncryptionResponse();
            response.setSuccess(false);
            response.setMessage("Internal error: " + e.getMessage());
            return response;
        }
    }

    public ImageDecryptionResponse extractTextFromImage(MultipartFile imageFile) {
        try {
            log.info("Extracting text from image: {}",
                    imageFile.getOriginalFilename());

            String extractedText = steganographyUtil.extractTextFromImage(imageFile);

            ImageDecryptionResponse response = new ImageDecryptionResponse();
            response.setSuccess(true);
            response.setMessage("Text successfully extracted");
            response.setExtractedText(extractedText);
            response.setTextLength(extractedText.length());

            log.info("Extraction successful. Text length: {}",
                    extractedText.length());

            return response;

        } catch (SteganographyUtil.SteganographyException e) {
            log.error("Steganography error: {}", e.getMessage());

            ImageDecryptionResponse response = new ImageDecryptionResponse();
            response.setSuccess(false);
            response.setMessage(e.getMessage());
            return response;

        } catch (Exception e) {
            log.error("Error extracting text: {}", e.getMessage(), e);

            ImageDecryptionResponse response = new ImageDecryptionResponse();
            response.setSuccess(false);
            response.setMessage("Internal error: " + e.getMessage());
            return response;
        }
    }

    public ImageCapacityResponse checkImageCapacity(MultipartFile imageFile, String text) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageFile.getBytes()));
            if (image == null) {
                return new ImageCapacityResponse(false, "Invalid image",
                        text.length(), 0, "unknown");
            }

            int capacity = steganographyUtil.calculateMaxCapacity(imageFile);
            boolean canHide = text.length() <= capacity;

            String message;
            if (canHide) {
                message = String.format("Image can hide text. Capacity: %d chars, Text: %d chars",
                        capacity, text.length());
            } else {
                message = String.format("Image capacity insufficient. Max: %d chars, Needed: %d chars",
                        capacity, text.length());
            }

            return new ImageCapacityResponse(canHide, message, text.length(),
                    imageFile.getSize(), steganographyUtil.getImageFormat(imageFile.getOriginalFilename()));

        } catch (Exception e) {
            log.error("Error checking capacity: {}", e.getMessage());
            return new ImageCapacityResponse(false, "Error: " + e.getMessage(),
                    text.length(), 0, "unknown");
        }
    }
}