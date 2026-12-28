package com.mlconf.adapters.in.rest;

import com.mlconf.adapters.in.rest.dto.ImportRequest;
import com.mlconf.adapters.in.rest.dto.ScanRequest;
import com.mlconf.adapters.in.rest.dto.SessionResponse;
import com.mlconf.core.application.dto.ScanOutcomeDTO;
import com.mlconf.core.application.dto.ScanRequestDTO;
import com.mlconf.core.application.usecase.ListSessionsUseCase;
import com.mlconf.adapters.in.rest.dto.SummaryResponse;
import com.mlconf.core.application.usecase.CreateSessionUseCase;
import com.mlconf.core.application.usecase.ExportSessionResultUseCase;
import com.mlconf.core.application.usecase.FinalizeSessionUseCase;
import com.mlconf.core.application.usecase.ImportConferenceListUseCase;
import com.mlconf.core.application.usecase.RegisterScanUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/sessions")
public class ConferenceController {

    private final CreateSessionUseCase createSessionUseCase;
    private final ImportConferenceListUseCase importConferenceListUseCase;
    private final RegisterScanUseCase registerScanUseCase;
    private final FinalizeSessionUseCase finalizeSessionUseCase;
    private final ExportSessionResultUseCase exportSessionResultUseCase;
    private final ListSessionsUseCase listSessionsUseCase;

    public ConferenceController(CreateSessionUseCase createSessionUseCase,
                                ImportConferenceListUseCase importConferenceListUseCase,
                                RegisterScanUseCase registerScanUseCase,
                                FinalizeSessionUseCase finalizeSessionUseCase,
                                ExportSessionResultUseCase exportSessionResultUseCase,
                                ListSessionsUseCase listSessionsUseCase) {
        this.createSessionUseCase = createSessionUseCase;
        this.importConferenceListUseCase = importConferenceListUseCase;
        this.registerScanUseCase = registerScanUseCase;
        this.finalizeSessionUseCase = finalizeSessionUseCase;
        this.exportSessionResultUseCase = exportSessionResultUseCase;
        this.listSessionsUseCase = listSessionsUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse createSession() {
        var snapshot = createSessionUseCase.execute();
        return SessionResponseMapper.fromSnapshot(snapshot);
    }

    @PostMapping("/{id}/import")
    public SessionResponse importList(@PathVariable("id") UUID sessionId,
                                      @Valid @RequestBody ImportRequest request) {
        var snapshot = importConferenceListUseCase.execute(sessionId, request.toCommand());
        return SessionResponseMapper.fromSnapshot(snapshot);
    }

    @PostMapping("/{id}/scans")
    public ScanOutcomeDTO registerScan(@PathVariable("id") UUID sessionId,
                                        @Valid @RequestBody ScanRequest request) {
        return registerScanUseCase.execute(sessionId, new ScanRequestDTO(request.packageId()));
    }

    @PostMapping("/{id}/finalize")
    public SessionResponse finalizeSession(@PathVariable("id") UUID sessionId) {
        var snapshot = finalizeSessionUseCase.execute(sessionId);
        return SessionResponseMapper.fromSnapshot(snapshot);
    }

    @GetMapping
    public List<SummaryResponse> listSessions() {
        return listSessionsUseCase.execute().stream().map(SummaryResponse::of).toList();
    }

    @GetMapping("/{id}")
    public SessionResponse exportSession(@PathVariable("id") UUID sessionId) {
        var snapshot = exportSessionResultUseCase.execute(sessionId);
        return SessionResponseMapper.fromSnapshot(snapshot);
    }
}
