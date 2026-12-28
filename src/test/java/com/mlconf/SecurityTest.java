package com.mlconf;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Attacks the running API. Each test comes from its own address, so one never uses up the limit of another. */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"mlconf.manager-password=the-manager-password", "mlconf.guard.strikes-to-block=8"})
class SecurityTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    private static final Set<String> OPEN_TO_EVERYONE = Set.of("POST /login");

    @LocalServerPort
    int port;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcClient jdbc;
    @Autowired
    RequestMappingHandlerMapping requestMappingHandlerMapping;

    private final HttpClient http = HttpClient.newHttpClient();

    /** Reads the routes from the application itself, so a new one is checked without anyone remembering it. */
    @Test
    void everyRouteIsClosedUnlessItIsOnTheList() throws Exception {
        var routes = new ArrayList<String>();
        requestMappingHandlerMapping.getHandlerMethods().forEach((route, method) -> {
            if (method.getBeanType().getPackageName().startsWith("com.mlconf")) {
                route.getMethodsCondition().getMethods().forEach(verb ->
                        route.getPatternValues().forEach(path -> routes.add(verb + " " + path)));
            }
        });

        // The framework adds this one by itself.
        routes.add("GET /error");
        assertThat(routes).containsAll(OPEN_TO_EVERYONE).hasSizeGreaterThan(10);
        for (String route : routes) {
            if (!OPEN_TO_EVERYONE.contains(route)) {
                String[] parts = route.replaceAll("\\{[^}]+}", UUID.randomUUID().toString()).split(" ");
                assertThat(send("10.0.0.1", parts[0], parts[1], Map.of()).statusCode()).as(route).isEqualTo(401);
            }
        }
        assertThat(send("10.0.0.1", "GET", "/a-route-from-the-future", null).statusCode()).isEqualTo(401);
    }

    @Test
    void guessingAPasswordStopsWorkingEvenWithTheRightOne() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertThat(login("10.0.1.1", "manager", "guess-number-" + i).statusCode()).isEqualTo(401);
        }

        assertThat(login("10.0.1.1", "manager", "the-manager-password").statusCode()).isEqualTo(429);
        assertThat(login("10.0.1.2", "manager", "the-manager-password").statusCode()).as("the manager, elsewhere").isEqualTo(200);
    }

    @Test
    void anAddressThatKeepsTryingAccountsIsBlockedForEverything() throws Exception {
        for (int i = 0; i < 8; i++) {
            login("10.0.2.1", "someone-" + i, "a-common-password");
        }

        var reading = send("10.0.2.1", "GET", "/sessions", null);
        assertThat(reading.statusCode()).isEqualTo(429);
        assertThat(reading.headers().firstValue("Retry-After")).contains("900");
        assertThat(send("10.0.2.2", "GET", "/sessions", null).statusCode()).as("someone else").isEqualTo(401);
    }

    @Test
    void aRequestFromAnotherSiteIsRefused() throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/sessions"))
                .header("X-Forwarded-For", "10.0.3.1").header("Cookie", signIn("10.0.3.1"))
                .POST(HttpRequest.BodyPublishers.noBody()).build();

        assertThat(http.send(request, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(403);
    }

    @ParameterizedTest
    @ValueSource(strings = {"' or '1'='1", "'; drop table conference_item; --", "\" or 1=1 --",
            "') union select id, username, password_hash from team_member --", "%", "\\", "$1", "${jndi:ldap://x}"})
    void sqlInTheInputIsJustText(String attack) throws Exception {
        String address = "10.0.4." + Math.floorMod(attack.hashCode(), 250);
        assertThat(login(address, attack, attack).statusCode()).isEqualTo(401);

        String cookie = signIn(address);
        String id = json.readTree(send(address, "POST", "/sessions", null, cookie).body()).get("sessionId").asString();
        send(address, "POST", "/sessions/" + id + "/import", Map.of("packages", List.of(Map.of("packageId", "1001"))), cookie);
        var scan = send(address, "POST", "/sessions/" + id + "/scans", Map.of("packageId", attack), cookie);

        assertThat(scan.statusCode()).isEqualTo(200);
        assertThat(scan.body()).contains("EXTRA");
        assertThat(jdbc.sql("select package_id from conference_extra_scan where session_id = ?").param(UUID.fromString(id))
                .query(String.class).single()).isEqualTo(attack);
    }

    @Test
    void strangeInputNeverBreaksTheServer() throws Exception {
        String longText = "x".repeat(5_000);
        assertThat(login("10.0.5.1", "a\0b", "x").statusCode()).isEqualTo(401);
        assertThat(login("10.0.5.1", longText, longText).statusCode()).isEqualTo(401);

        String cookie = signIn("10.0.5.2");
        assertThat(send("10.0.5.2", "GET", "/sessions/a%00b", null, cookie).statusCode()).isEqualTo(400);
        assertThat(send("10.0.5.2", "POST", "/team", Map.of("username", "a\0bcd", "password", "a-long-password", "role", "OPERATOR"), cookie)
                .statusCode()).isEqualTo(400);
        assertThat(send("10.0.5.2", "POST", "/team", Map.of("username", "abcd", "password", longText, "role", "OPERATOR"), cookie)
                .body()).contains("PASSWORD_TOO_LONG");
    }

    @Test
    void answersCarryTheSecurityHeadersAndNoTrace() throws Exception {
        var answer = send("10.0.6.1", "GET", "/sessions/" + UUID.randomUUID(), null, signIn("10.0.6.1"));

        assertThat(answer.statusCode()).isEqualTo(404);
        assertThat(answer.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
        assertThat(answer.headers().firstValue("Cache-Control")).hasValueSatisfying(value -> assertThat(value).contains("no-store"));
        assertThat(answer.headers().firstValue("Server")).isEmpty();
        assertThat(answer.body()).doesNotContain("trace", "Exception", "com.mlconf");
    }

    private String signIn(String address) throws Exception {
        return login(address, "manager", "the-manager-password").headers().allValues("Set-Cookie").stream()
                .filter(cookie -> cookie.startsWith("mlconf_session")).findFirst().orElseThrow().split(";")[0];
    }

    private HttpResponse<String> login(String address, String username, String password) throws Exception {
        return send(address, "POST", "/login", Map.of("username", username, "password", password));
    }

    private HttpResponse<String> send(String address, String method, String path, Object body) throws Exception {
        return send(address, method, path, body, "unrelated=1");
    }

    private HttpResponse<String> send(String address, String method, String path, Object body, String cookie) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("X-Forwarded-For", address)
                .header("Content-Type", "application/json")
                .header("Cookie", "XSRF-TOKEN=token; " + cookie).header("X-XSRF-TOKEN", "token")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
