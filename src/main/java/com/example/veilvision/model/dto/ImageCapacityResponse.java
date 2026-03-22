package com.example.veilvision.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImageCapacityResponse {
    private boolean canHide;
    private String message;
    private int textLength;
    private long imageSizeBytes;
    private String imageFormat;
}