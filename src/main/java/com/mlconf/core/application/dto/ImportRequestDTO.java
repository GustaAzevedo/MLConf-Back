package com.mlconf.core.application.dto;

import com.mlconf.core.domain.conference.model.ExpectedPackage;

import java.util.List;
import java.util.Objects;

public record ImportRequestDTO(List<ExpectedPackage> packages) {
    public ImportRequestDTO {
        Objects.requireNonNull(packages, "packages must not be null");
    }
}
