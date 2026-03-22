package com.example.veilvision.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImageDecryptionResponse {
    private boolean success;
    private String message;
    private String extractedText;
    private int textLength;
}