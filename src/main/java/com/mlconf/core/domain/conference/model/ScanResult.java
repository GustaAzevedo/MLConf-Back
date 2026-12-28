package com.mlconf.core.domain.conference.model;

import java.util.Objects;

/** Outcome of a scan: the package is on the expected list, or it is extra. */
public sealed interface ScanResult {

    /** Repeated when the package had already been scanned. */
    record Confirmed(ConferenceItem item, boolean repeated) implements ScanResult {
        public Confirmed {
            Objects.requireNonNull(item, "item must not be null");
        }
    }

    record Extra(String packageId) implements ScanResult {
        public Extra {
            Objects.requireNonNull(packageId, "packageId must not be null");
        }
    }
}
