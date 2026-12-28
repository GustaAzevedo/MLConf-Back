package com.mlconf.core.application.usecase.impl;

import com.mlconf.core.application.dto.ScanRequestDTO;
import com.mlconf.core.application.dto.ScanOutcomeDTO;
import com.mlconf.core.application.error.NotFoundException;
import com.mlconf.core.application.usecase.RegisterScanUseCase;
import com.mlconf.core.domain.conference.model.ConferenceSession;
import com.mlconf.core.domain.conference.model.ScanResult;
import com.mlconf.core.domain.conference.model.SessionTotals;
import com.mlconf.core.domain.conference.model.enums.IssueCategory;
import com.mlconf.core.domain.conference.repository.ConferenceItemRepository;
import com.mlconf.core.domain.conference.repository.ConferenceSessionRepository;
import com.mlconf.core.domain.conference.repository.ExtraScanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.UUID;

public final class RegisterScanUseCaseImpl implements RegisterScanUseCase {

    private static final Logger logger = LoggerFactory.getLogger(RegisterScanUseCaseImpl.class);

    private final ConferenceSessionRepository sessionRepository;
    private final ConferenceItemRepository itemRepository;
    private final ExtraScanRepository extraScanRepository;

    public RegisterScanUseCaseImpl(ConferenceSessionRepository sessionRepository,
                                   ConferenceItemRepository itemRepository,
                                   ExtraScanRepository extraScanRepository) {
        this.sessionRepository = Objects.requireNonNull(sessionRepository, "sessionRepository must not be null");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository must not be null");
        this.extraScanRepository = Objects.requireNonNull(extraScanRepository, "extraScanRepository must not be null");
    }

    @Override
    public ScanOutcomeDTO execute(UUID sessionId, ScanRequestDTO request) {
        Objects.requireNonNull(sessionId, "sessionId must not be null");
        Objects.requireNonNull(request, "request must not be null");

        ConferenceSession session = sessionRepository.findByIdForUpdate(sessionId)
            .orElseThrow(() -> new NotFoundException("session not found: " + sessionId));

        String packageId = request.packageId().trim();
        var expected = itemRepository.findBySessionIdAndPackageId(sessionId, packageId);
        ScanResult result = session.registerScan(totals(sessionId), expected, packageId);

        ScanOutcomeDTO.Result outcome;
        IssueCategory issue = null;
        if (result instanceof ScanResult.Confirmed confirmed) {
            itemRepository.save(sessionId, confirmed.item());
            outcome = confirmed.repeated() ? ScanOutcomeDTO.Result.REPEATED : ScanOutcomeDTO.Result.CONFIRMED;
            issue = confirmed.item().getIssueCategory();
        } else {
            extraScanRepository.save(sessionId, packageId);
            outcome = ScanOutcomeDTO.Result.EXTRA;
        }
        logger.info("Scan registered: sessionId={}, result={}", sessionId, outcome);
        return new ScanOutcomeDTO(packageId, outcome, issue, totals(sessionId));
    }

    private SessionTotals totals(UUID sessionId) {
        return new SessionTotals(itemRepository.countBySessionId(sessionId),
                itemRepository.countConfirmedBySessionId(sessionId), extraScanRepository.countBySessionId(sessionId));
    }
}
