package com.mlconf.core.application.team;

import com.mlconf.core.application.error.ApplicationException;
import com.mlconf.core.application.error.NotFoundException;
import com.mlconf.core.domain.common.DomainException;
import com.mlconf.core.domain.common.ErrorCode;
import com.mlconf.core.domain.team.PasswordHasher;
import com.mlconf.core.domain.team.Role;
import com.mlconf.core.domain.team.TeamMember;
import com.mlconf.core.domain.team.TeamRepository;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Who can sign in, and as what. */
public final class Team {

    private static final int MIN_PASSWORD = 10;
    /** bcrypt ignores everything after 72 bytes. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final TeamRepository members;
    private final PasswordHasher passwords;
    private final Clock clock;
    private final String unknownMemberHash;

    public Team(TeamRepository members, PasswordHasher passwords, Clock clock) {
        this.members = members;
        this.passwords = passwords;
        this.clock = clock;
        this.unknownMemberHash = passwords.hash(UUID.randomUUID().toString());
    }

    /** Same answer and similar time for an unknown name and a wrong password, so it doesn't reveal who is on the team. */
    public TeamMember authenticate(String username, String password) {
        String name = TeamMember.normalize(username);
        Optional<TeamMember> member = name.indexOf(0) >= 0 ? Optional.empty() : members.findByUsername(name);
        String hash = member.map(TeamMember::passwordHash).orElse(unknownMemberHash);
        boolean matches = password != null && !tooLong(password) && passwords.matches(password, hash);
        return member.filter(found -> matches && found.active())
                .orElseThrow(() -> new ApplicationException(ErrorCode.INVALID_CREDENTIALS, "username or password is wrong"));
    }

    /** Someone who can still use the system right now, whatever was true when they signed in. */
    public Optional<TeamMember> active(UUID id) {
        return members.findById(id).filter(TeamMember::active);
    }

    public List<TeamMember> list() {
        return members.findActive();
    }

    public TeamMember add(String username, String password, Role role) {
        if (password == null || password.length() < MIN_PASSWORD) {
            throw new ApplicationException(ErrorCode.WEAK_PASSWORD, "password needs at least " + MIN_PASSWORD + " characters");
        }
        if (tooLong(password)) {
            throw new ApplicationException(ErrorCode.PASSWORD_TOO_LONG, "password accepts up to " + MAX_PASSWORD_BYTES + " bytes");
        }
        String name = TeamMember.normalize(username);
        var member = new TeamMember(UUID.randomUUID(), name, passwords.hash(password), role, true, clock.instant());
        if (members.findByUsername(name).isPresent()) {
            throw new DomainException(ErrorCode.USERNAME_IN_USE, "username is already in use");
        }
        members.save(member);
        return member;
    }

    /** Managers can't remove themselves, so the team never ends up without one. */
    public void remove(UUID id, UUID requestedBy) {
        if (id.equals(requestedBy)) {
            throw new DomainException(ErrorCode.OWN_ACCOUNT, "ask another manager to remove your account");
        }
        members.save(active(id).orElseThrow(() -> new NotFoundException("member not found")).deactivate());
    }

    public void createFirstManager(String username, String password) {
        if (members.isEmpty()) {
            add(username, password, Role.MANAGER);
        }
    }

    private static boolean tooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
    }
}
