package com.example.veilvision.util;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
@Slf4j
public class SteganographyUtil {

    private static final String DELIMITER = "###END###";
    private static final int MAX_IMAGE_SIZE = 50 * 1024 * 1024;


    public String hideTextInImage(MultipartFile imageFile, String text) throws IOException {
        try {
            validateInputs(imageFile, text);

            BufferedImage originalImage = ImageIO.read(new ByteArrayInputStream(imageFile.getBytes()));
            if (originalImage == null) {
                throw new SteganographyException("Invalid image file");
            }

            String fullText = text + DELIMITER;

            String binaryText = textToBinary(fullText);

            validateCapacity(originalImage, binaryText.length());

            BufferedImage stegoImage = embedLSB(originalImage, binaryText);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(stegoImage, "png", baos);

            return Base64.getEncoder().encodeToString(baos.toByteArray());

        } catch (Exception e) {
            log.error("Error hiding text: {}", e.getMessage(), e);
            throw new SteganographyException("Failed to hide text: " + e.getMessage());
        }
    }

    public String extractTextFromImage(MultipartFile imageFile) throws IOException {
        try {
            validateImage(imageFile);

            BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageFile.getBytes()));
            if (image == null) {
                throw new SteganographyException("Invalid image file");
            }

            String binary = extractAllLSBs(image);

            String delimiterBinary = textToBinary(DELIMITER);
            int delimiterIndex = binary.indexOf(delimiterBinary);

            if (delimiterIndex == -1) {
                throw new SteganographyException("No encoded message found");
            }

            String textBinary = binary.substring(0, delimiterIndex);

            return binaryToText(textBinary);

        } catch (Exception e) {
            log.error("Error extracting text: {}", e.getMessage(), e);
            throw new SteganographyException("Failed to extract text: " + e.getMessage());
        }
    }

    private BufferedImage embedLSB(BufferedImage image, String binaryText) {
        int width = image.getWidth();
        int height = image.getHeight();
        BufferedImage stegoImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        int binaryIndex = 0;
        int totalBits = binaryText.length();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);

                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;


                if (binaryIndex < totalBits) {
                    char bit = binaryText.charAt(binaryIndex);
                    r = (r & 0xFE) | (bit == '1' ? 1 : 0);
                    binaryIndex++;
                }

                if (binaryIndex < totalBits) {
                    char bit = binaryText.charAt(binaryIndex);
                    g = (g & 0xFE) | (bit == '1' ? 1 : 0);
                    binaryIndex++;
                }

                if (binaryIndex < totalBits) {
                    char bit = binaryText.charAt(binaryIndex);
                    b = (b & 0xFE) | (bit == '1' ? 1 : 0);
                    binaryIndex++;
                }

                int newRGB = (255 << 24) | (r << 16) | (g << 8) | b;
                stegoImage.setRGB(x, y, newRGB);
            }
        }
        return stegoImage;
    }

    private String extractAllLSBs(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        StringBuilder binary = new StringBuilder();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);

                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                binary.append(r & 1);
                binary.append(g & 1);
                binary.append(b & 1);
            }
        }

        return binary.toString();
    }

    public String textToBinary(String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        StringBuilder binary = new StringBuilder();

        for (byte b : bytes) {
            String binaryByte = String.format("%8s", Integer.toBinaryString(b & 0xFF))
                    .replace(' ', '0');
            binary.append(binaryByte);
        }

        return binary.toString();
    }


    private String binaryToText(String binary) {

        int length = binary.length();
        if (length % 8 != 0) {
            binary = binary.substring(0, length - (length % 8));
        }

        byte[] bytes = new byte[binary.length() / 8];

        for (int i = 0; i < binary.length(); i += 8) {
            String byteStr = binary.substring(i, Math.min(binary.length(), i + 8));
            bytes[i / 8] = (byte) Integer.parseInt(byteStr, 2);
        }

        return new String(bytes, StandardCharsets.UTF_8);
    }


    public int calculateMaxCapacity(MultipartFile imageFile) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageFile.getBytes()));
        if (image == null) {
            return 0;
        }

        int width = image.getWidth();
        int height = image.getHeight();
        int totalPixels = width * height;

        int maxBits = totalPixels * 3;
        int maxBytes = maxBits / 8;

        int delimiterBytes = DELIMITER.getBytes(StandardCharsets.UTF_8).length;

        return Math.max(0, maxBytes - delimiterBytes);
    }

    private void validateInputs(MultipartFile imageFile, String text) {
        if (imageFile == null || imageFile.isEmpty()) {
            throw new SteganographyException("Image is required");
        }

        if (text == null || text.trim().isEmpty()) {
            throw new SteganographyException("Text cannot be empty");
        }

        if (text.length() > 100000) {
            throw new SteganographyException("Text too long (max 100,000 chars)");
        }

        if (imageFile.getSize() > MAX_IMAGE_SIZE) {
            throw new SteganographyException("Image too large (max 50MB)");
        }
    }

    private void validateCapacity(BufferedImage image, int binaryLength) {
        int width = image.getWidth();
        int height = image.getHeight();
        int maxBits = width * height * 3;

        if (binaryLength > maxBits) {
            throw new SteganographyException(
                    String.format("Message too large. Max: %d bits, Needed: %d bits",
                            maxBits, binaryLength));
        }
    }

    private void validateImage(MultipartFile imageFile) {
        if (imageFile == null || imageFile.isEmpty()) {
            throw new SteganographyException("Image is required");
        }

        if (imageFile.getSize() > MAX_IMAGE_SIZE) {
            throw new SteganographyException("Image too large (max 50MB)");
        }
    }

    public String getImageFormat(String filename) {
        if (filename == null) {
            return "png";
        }

        String lower = filename.toLowerCase();
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "jpg";
        }
        if (lower.endsWith(".png")) {
            return "png";
        }
        if (lower.endsWith(".bmp")) {
            return "bmp";
        }
        if (lower.endsWith(".gif")) {
            return "gif";
        }

        return "png";
    }

    public static class SteganographyException extends RuntimeException {
        public SteganographyException(String message) {
            super(message);
        }
    }
}