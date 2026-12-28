package com.mlconf.adapters.in.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ScanRequest(@NotBlank @Size(max = 80) @Pattern(regexp = ScanRequest.PRINTABLE, message = "accepts only plain letters, numbers and symbols") String packageId) {
    /** What a barcode can carry. Control characters would only break the database or disguise a code. */
    static final String PRINTABLE = "[\\x20-\\x7E]*";
}
