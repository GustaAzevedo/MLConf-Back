package com.mlconf.core.application.usecase;

import com.mlconf.core.application.dto.ScanRequestDTO;
import com.mlconf.core.application.dto.ScanOutcomeDTO;

import java.util.UUID;

public interface RegisterScanUseCase {

    ScanOutcomeDTO execute(UUID sessionId, ScanRequestDTO request);
}
