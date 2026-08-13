package ru.varino.supportagent.integration.myitmo.pass;

import api.myitmo.MyItmo;
import api.myitmo.model.SimpleResponse;
import api.myitmo.model.other.QrData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.io.IOException;

@Slf4j
@Service
@RequiredArgsConstructor
public class QrCodeService {
    private final MyItmo myItmo;

    public QrData qrCodeGen() throws IOException {
        long startedAt = System.nanoTime();
        log.info("Requesting MyITMO QR pass");
        SimpleResponse<QrData> response = myItmo.getApi().getQrCode().execute().body();
        log.info("Received MyITMO QR pass response in {} ms", (System.nanoTime() - startedAt) / 1_000_000);
        return response == null ? null : response.getResponse();
    }
}
