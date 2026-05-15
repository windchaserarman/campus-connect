package com.campusconnect.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.Base64;

/**
 * QRCodeService - Responsible for generating QR codes for tickets
 * 
 * QR codes are encoded with unique ticket identifiers and contain data like:
 * - Ticket ID
 * - User ID
 * - Event ID
 * - Timestamp
 * - Verification token
 */
@Service
public class QRCodeService {

    private static final int QR_CODE_WIDTH = 300;
    private static final int QR_CODE_HEIGHT = 300;

    /**
     * Generate a QR code from the provided data
     * 
     * @param qrData the data to encode in the QR code (typically ticket info)
     * @return Base64 encoded PNG image of the QR code
     * @throws RuntimeException if QR code generation fails
     */
    public String generateQRCode(String qrData) {
        try {
            // MultiFormatWriter is used to write various barcode formats
            // Here we use QR_CODE format which is most suitable for tickets
            MultiFormatWriter multiFormatWriter = new MultiFormatWriter();
            
            // Encode the data into a BitMatrix (2D array of boolean values)
            // Each true value represents a black module, false = white module
            BitMatrix bitMatrix = multiFormatWriter.encode(
                qrData,
                BarcodeFormat.QR_CODE,
                QR_CODE_WIDTH,
                QR_CODE_HEIGHT
            );

            // Convert BitMatrix to PNG image in memory (ByteArrayOutputStream)
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);
            
            // Encode the PNG bytes to Base64 for easy transmission and storage
            byte[] qrCodeImage = outputStream.toByteArray();
            return Base64.getEncoder().encodeToString(qrCodeImage);
            
        } catch (WriterException | java.io.IOException e) {
            throw new RuntimeException("Failed to generate QR code: " + e.getMessage(), e);
        }
    }

    /**
     * Generate QR code data string from ticket information
     * 
     * This method creates a unique string containing ticket details that will be
     * encoded in the QR code. The format is designed to be parsed during verification.
     * 
     * @param ticketId unique ticket identifier
     * @param userId user who booked the ticket
     * @param eventId event associated with the ticket
     * @param verificationToken secure token for verification
     * @return formatted string containing all ticket information
     */
    public String generateQRData(Long ticketId, Long userId, Long eventId, String verificationToken) {
        // Format: TICKETID:USERID:EVENTID:TOKEN
        // This format is easy to parse during QR verification
        return String.format("TICKET:%d|USER:%d|EVENT:%d|TOKEN:%s|TIMESTAMP:%d",
            ticketId, userId, eventId, verificationToken, System.currentTimeMillis());
    }
}
