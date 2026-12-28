package com.mlconf.adapters.in.web;

import com.mlconf.core.application.team.Team;
import com.mlconf.core.domain.team.PasswordHasher;
import com.mlconf.core.domain.team.Role;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.util.Set;
import java.util.UUID;

@Configuration
class SecurityConfig {

    @Bean
    PasswordHasher passwordHasher() {
        var encoder = new BCryptPasswordEncoder(12);
        return new PasswordHasher() {
            @Override
            public String hash(String password) {
                return encoder.encode(password);
            }

            @Override
            public boolean matches(String password, String hash) {
                return encoder.matches(password, hash);
            }
        };
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, SecurityContextRepository contexts, Team team,
                                 @Value("${springdoc.api-docs.enabled:false}") boolean docs) throws Exception {
        var csrf = new CsrfTokenRequestAttributeHandler();
        // Loads the token on every request, so the first GET already gives the browser its cookie.
        csrf.setCsrfRequestAttributeName(null);
        var tokens = CookieCsrfTokenRepository.withHttpOnlyFalse();
        // The screens live at "/" and the API at "/api". Without this, they couldn't read the cookie.
        tokens.setCookiePath("/");
        var manager = only(team, Role.MANAGER);
        var anyone = only(team, Role.MANAGER, Role.OPERATOR);
        return http
                .securityContext(context -> context.securityContextRepository(contexts))
                .csrf(config -> config
                        .csrfTokenRepository(tokens)
                        .csrfTokenRequestHandler(csrf))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.POST, "/login").permitAll()
                        // Error answers go out, but nobody opens the error page as a route.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health/**").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**").access((who, what) -> new AuthorizationDecision(docs))
                        .requestMatchers(HttpMethod.GET, "/me", "/sessions", "/sessions/{id}").access(anyone)
                        .requestMatchers(HttpMethod.POST, "/logout", "/sessions/{id}/scans").access(anyone)
                        .requestMatchers(HttpMethod.POST, "/sessions", "/sessions/{id}/import", "/sessions/{id}/finalize").access(manager)
                        .requestMatchers("/team", "/team/{id}").access(manager)
                        // A route added later stays closed until someone decides who can use it.
                        .anyRequest().denyAll())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .build();
    }

    /** Asks the team on every request, so whoever is removed loses access at once, even with an open session. */
    private static AuthorizationManager<RequestAuthorizationContext> only(Team team, Role... roles) {
        var allowed = Set.of(roles);
        return (authentication, request) -> {
            var who = authentication.get();
            return new AuthorizationDecision(who != null && who.isAuthenticated() && !(who instanceof AnonymousAuthenticationToken)
                    && team.active(UUID.fromString(who.getName())).filter(member -> allowed.contains(member.role())).isPresent());
        };
    }
}
