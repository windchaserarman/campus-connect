package com.campusconnect.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * ScanVerificationRequest - DTO for verifying/scanning a QR code ticket
 * Contains the QR data that was scanned from the ticket
 */
public class ScanVerificationRequest {

    @NotBlank(message = "QR data is required")
    private String qrData; // The decoded QR code data

    public ScanVerificationRequest() {
    }

    public ScanVerificationRequest(String qrData) {
        this.qrData = qrData;
    }

    public String getQrData() {
        return qrData;
    }

    public void setQrData(String qrData) {
        this.qrData = qrData;
    }
}
