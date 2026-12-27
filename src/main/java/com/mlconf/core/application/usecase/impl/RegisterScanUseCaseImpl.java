package com.mlconf.core.application.usecase.impl;

import com.mlconf.core.application.dto.ScanRequestDTO;
import com.mlconf.core.application.dto.SessionSnapshotDTO;
import com.mlconf.core.application.error.NotFoundException;
import com.mlconf.core.application.mapper.SessionSnapshotMapper;
import com.mlconf.core.application.usecase.RegisterScanUseCase;
import com.mlconf.core.domain.conference.model.ConferenceItem;
import com.mlconf.core.domain.conference.model.ConferenceSession;
import com.mlconf.core.domain.conference.model.ScanResult;
import com.mlconf.core.domain.conference.repository.ConferenceItemRepository;
import com.mlconf.core.domain.conference.repository.ConferenceSessionRepository;
import com.mlconf.core.domain.conference.repository.ExtraScanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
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
    public SessionSnapshotDTO execute(UUID sessionId, ScanRequestDTO request) {
        Objects.requireNonNull(sessionId, "sessionId must not be null");
        Objects.requireNonNull(request, "request must not be null");

        ConferenceSession session = sessionRepository.findByIdForUpdate(sessionId)
            .orElseThrow(() -> new NotFoundException("session not found: " + sessionId));

        List<ConferenceItem> currentItems = itemRepository.findAllBySessionId(sessionId);
        ScanResult result = session.registerScan(currentItems, request.packageId());

        if (result instanceof ScanResult.Confirmed confirmed) {
            itemRepository.save(sessionId, confirmed.item());
        } else if (result instanceof ScanResult.Extra extra) {
            extraScanRepository.save(sessionId, extra.packageId());
        }

        logger.info("Scan registered: sessionId={}, result={}", sessionId, result.getClass().getSimpleName());

        List<ConferenceItem> resultItems = itemRepository.findAllBySessionId(sessionId);
        return SessionSnapshotMapper.toSnapshot(session, resultItems, extraScanRepository.findAllBySessionId(sessionId));
    }
}
