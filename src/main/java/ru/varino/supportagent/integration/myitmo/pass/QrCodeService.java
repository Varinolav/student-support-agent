package ru.varino.supportagent.integration.myitmo.pass;

import api.myitmo.MyItmo;
import api.myitmo.model.SimpleResponse;
import api.myitmo.model.other.QrData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.varino.supportagent.integration.myitmo.MyItmoUnavailableException;
import java.io.IOException;

@Slf4j
@Service
@RequiredArgsConstructor
public class QrCodeService {
    private final MyItmo myItmo;

    public QrData qrCodeGen() {
        long startedAt = System.nanoTime();
        log.info("Requesting MyITMO QR pass");
        try {
            SimpleResponse<QrData> response = myItmo.getApi().getQrCode().execute().body();
            log.info("Received MyITMO QR pass response in {} ms", (System.nanoTime() - startedAt) / 1_000_000);
            return response == null ? null : response.getResponse();
        } catch (IOException exception) {
            throw new MyItmoUnavailableException("Unable to load MyITMO QR pass", exception);
        }
    }
}
