package com.mlconf.core.application.usecase;

import com.mlconf.core.domain.conference.model.SessionSummary;

import java.util.List;

public interface ListSessionsUseCase {
    List<SessionSummary> execute();
}
