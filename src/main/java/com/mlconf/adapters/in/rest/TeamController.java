package com.mlconf.adapters.in.rest;

import com.mlconf.adapters.in.web.guard.LoginAttempts;
import com.mlconf.core.application.error.ApplicationException;
import com.mlconf.core.application.team.Team;
import com.mlconf.core.domain.team.Role;
import com.mlconf.core.domain.team.TeamMember;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

/** Signing in and deciding who else can. */
@RestController
public class TeamController {

    record Credentials(String username, String password) {
        /** Keeps the password out of logs. */
        @Override
        public String toString() {
            return "Credentials[]";
        }
    }

    record NewMember(String username, String password, Role role) {
        @Override
        public String toString() {
            return "NewMember[role=" + role + "]";
        }
    }

    record Member(UUID id, String username, Role role) {
        static Member of(TeamMember member) {
            return new Member(member.id(), member.username(), member.role());
        }
    }

    private final Team team;
    private final SecurityContextRepository contexts;
    private final LoginAttempts attempts;

    TeamController(Team team, SecurityContextRepository contexts, LoginAttempts attempts) {
        this.team = team;
        this.contexts = contexts;
        this.attempts = attempts;
    }

    @PostMapping("/login")
    Member login(@RequestBody Credentials body, HttpServletRequest request, HttpServletResponse response) {
        attempts.check(body.username(), request);
        TeamMember member;
        try {
            member = team.authenticate(body.username(), body.password());
        } catch (ApplicationException ex) {
            attempts.failed(body.username(), request);
            throw ex;
        }
        attempts.succeeded(body.username(), request);

        // A new session ID stops someone from fixing the ID before the login.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                member.id().toString(), null, AuthorityUtils.NO_AUTHORITIES));
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        return Member.of(member);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        var session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    @GetMapping("/me")
    Member me(Principal principal) {
        return Member.of(team.active(id(principal)).orElseThrow());
    }

    @GetMapping("/team")
    List<Member> list() {
        return team.list().stream().map(Member::of).toList();
    }

    @PostMapping("/team")
    @ResponseStatus(HttpStatus.CREATED)
    Member add(@RequestBody NewMember body) {
        return Member.of(team.add(body.username(), body.password(), body.role()));
    }

    @DeleteMapping("/team/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable UUID id, Principal principal) {
        team.remove(id, id(principal));
    }

    private static UUID id(Principal principal) {
        return UUID.fromString(principal.getName());
    }
}
