package com.mlconf.adapters.in.rest.dto;

import com.mlconf.core.application.dto.ImportRequestDTO;
import com.mlconf.core.domain.conference.model.ExpectedPackage;
import com.mlconf.core.domain.conference.model.enums.IssueCategory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ImportRequest(@NotEmpty @Size(max = 10_000) List<@NotNull @Valid PackageRequest> packages) {

    public record PackageRequest(@NotBlank @Size(max = 80)
                                 @Pattern(regexp = ScanRequest.PRINTABLE, message = "accepts only plain letters, numbers and symbols") String packageId, IssueCategory issueCategory) {
    }

    public ImportRequestDTO toCommand() {
        return new ImportRequestDTO(packages.stream()
                .map(item -> new ExpectedPackage(item.packageId(), item.issueCategory()))
                .toList());
    }
}
