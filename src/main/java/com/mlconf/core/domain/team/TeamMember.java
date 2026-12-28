package com.mlconf.core.domain.team;

import com.mlconf.core.domain.common.DomainException;
import com.mlconf.core.domain.common.ErrorCode;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/** Someone who signs in. A member who leaves is deactivated, never deleted. */
public record TeamMember(UUID id, String username, String passwordHash, Role role, boolean active, Instant createdAt) {

    private static final Pattern USERNAME = Pattern.compile("[a-z0-9][a-z0-9._-]{2,39}");

    public TeamMember {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        if (role == null) {
            throw new DomainException(ErrorCode.VALIDATION_ERROR, "role must not be null");
        }
        if (username == null || !USERNAME.matcher(username).matches()) {
            throw new DomainException(ErrorCode.INVALID_USERNAME, "username needs 3 to 40 letters, numbers, dots or hyphens");
        }
    }

    public static String normalize(String username) {
        return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
    }

    public TeamMember deactivate() {
        return new TeamMember(id, username, passwordHash, role, false, createdAt);
    }

    /** Keeps the hash out of logs. */
    @Override
    public String toString() {
        return "TeamMember[id=" + id + ", role=" + role + ", active=" + active + "]";
    }
}
