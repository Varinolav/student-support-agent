package ru.varino.supportagent.integration.myitmo.pass;

import api.myitmo.model.other.QrData;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
@RequiredArgsConstructor
public class QrCodeImageService {
    private static final int QR_SIZE = 600;

    private final QrCodeService qrCodeService;

    public byte[] getFreshQrPng() throws IOException, WriterException {
        QrData qrData = qrCodeService.qrCodeGen();
        if (qrData == null || qrData.getQrHex() == null || qrData.getQrHex().isBlank()) {
            throw new IOException("MyITMO did not return a QR pass");
        }

        BitMatrix matrix = new QRCodeWriter().encode(
                qrData.getQrHex(),
                BarcodeFormat.QR_CODE,
                QR_SIZE,
                QR_SIZE
        );

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            MatrixToImageWriter.writeToStream(matrix, "PNG", output);
            return output.toByteArray();
        }
    }
}
