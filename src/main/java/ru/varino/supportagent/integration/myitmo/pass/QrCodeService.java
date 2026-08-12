package ru.varino.supportagent.integration.myitmo.pass;

import api.myitmo.MyItmo;
import api.myitmo.model.SimpleResponse;
import api.myitmo.model.other.QrData;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.io.IOException;

@Service
@RequiredArgsConstructor
public class QrCodeService {
    private final MyItmo myItmo;

    public QrData qrCodeGen() throws IOException {
        SimpleResponse<QrData> response =  myItmo.getApi().getQrCode().execute().body();
        return response == null ? null : response.getResponse();
    }
}
