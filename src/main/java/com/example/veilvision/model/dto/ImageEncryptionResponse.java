package com.example.veilvision.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImageEncryptionResponse {
    private boolean success;
    private String message;
    private String encryptedImageBase64;
    private String imageFormat;
    private int originalTextLength;
    private int hiddenTextLength;
}