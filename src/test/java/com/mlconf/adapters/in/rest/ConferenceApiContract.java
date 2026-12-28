package com.mlconf.adapters.in.rest;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What the API promises, whatever the database behind it. */
@SpringBootTest
@AutoConfigureMockMvc
abstract class ConferenceApiContract {

    private static final String LIST = """
            {"packages": [
              {"packageId": "101", "issueCategory": "DAMAGED_PRODUCT"},
              {"packageId": "102"}
            ]}""";

    @Autowired
    private MockMvc mvc;
    private MockHttpSession manager;

    @BeforeEach
    void signIn() throws Exception {
        manager = login("manager", "the-manager-password");
    }

    @Test
    void checksPackagesFromImportToFinalize() throws Exception {
        var id = createSession();
        send(id, "import", LIST)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].issueCategory").value("DAMAGED_PRODUCT"));

        scan(id, "101").andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("CONFIRMED"))
                .andExpect(jsonPath("$.issueCategory").value("DAMAGED_PRODUCT"))
                .andExpect(jsonPath("$.totals.confirmed").value(1));
        scan(id, "101").andExpect(status().isOk()).andExpect(jsonPath("$.result").value("REPEATED"));
        scan(id, "999").andExpect(status().isOk()).andExpect(jsonPath("$.result").value("EXTRA"))
                .andExpect(jsonPath("$.totals.extras").value(1));

        send(id, "finalize", "").andExpect(status().isOk());

        mvc.perform(get("/sessions/{id}", id).session(manager))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINALIZED"))
                .andExpect(jsonPath("$.items[*].packageId", contains("101", "102")))
                .andExpect(jsonPath("$.items[*].state", contains("CONFIRMED", "MISSING")))
                .andExpect(jsonPath("$.extras", contains("999")));
    }

    @Test
    void rejectsChangesThatBreakTheRules() throws Exception {
        var id = createSession();
        scan(id, "101").andExpect(status().isConflict());
        send(id, "import", LIST).andExpect(status().isOk());
        send(id, "import", LIST).andExpect(status().isConflict());
        send(id, "finalize", "").andExpect(status().isOk());
        scan(id, "101").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SESSION_FINALIZED"));
    }

    @Test
    void rejectsInvalidInputWithoutLeakingDetails() throws Exception {
        var id = createSession();
        send(id, "import", "{\"packages\": []}").andExpect(status().isBadRequest());
        send(id, "import", "{\"packages\": [null]}").andExpect(status().isBadRequest());
        send(id, "import", "{\"packages\": [{\"packageId\": \"1\", \"issueCategory\": \"NOPE\"}]}").andExpect(status().isBadRequest());
        send(id, "import", "{not json").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("malformed request body"));
        scan(id, " ").andExpect(status().isBadRequest());
        scan(id, "9".repeat(81)).andExpect(status().isBadRequest());

        mvc.perform(get("/sessions/{id}", "not-a-uuid").session(manager)).andExpect(status().isBadRequest());
        mvc.perform(get("/sessions/{id}", UUID.randomUUID()).session(manager)).andExpect(status().isNotFound());
        mvc.perform(get("/unknown").session(manager)).andExpect(status().isForbidden());
        scan(id, "a\\u0000b").andExpect(status().isBadRequest());
        mvc.perform(get("/sessions/{id}", id).session(manager)).andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void neverConfirmsAPackageAfterTheSessionIsFinalized() throws Exception {
        for (int round = 0; round < 10; round++) {
            var id = createSession();
            send(id, "import", LIST).andExpect(status().isOk());

            var calls = new ArrayList<Callable<Integer>>();
            calls.add(() -> scan(id, "101").andReturn().getResponse().getStatus());
            calls.add(() -> send(id, "finalize", "").andReturn().getResponse().getStatus());
            int scanStatus;
            try (var pool = new Pool()) {
                var results = pool.executor.invokeAll(calls);
                scanStatus = results.get(0).get();
                assertThat(results.get(1).get()).isEqualTo(200);
            }

            mvc.perform(get("/sessions/{id}", id).session(manager))
                    .andExpect(jsonPath("$.items[0].state").value(scanStatus == 200 ? "CONFIRMED" : "MISSING"));
        }
    }

    @Test
    void listsTheNewestChecksWithTheirTotals() throws Exception {
        var older = createSession();
        var id = createSession();
        send(id, "import", LIST).andExpect(status().isOk());
        scan(id, "101");
        scan(id, "999");

        mvc.perform(get("/sessions").session(manager))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sessionId").value(id))
                .andExpect(jsonPath("$[0].totals.expected").value(2))
                .andExpect(jsonPath("$[0].totals.confirmed").value(1))
                .andExpect(jsonPath("$[0].totals.extras").value(1))
                .andExpect(jsonPath("$[1].sessionId").value(older));
    }

    @Test
    void operatorsScanButOnlyManagersDecide() throws Exception {
        var id = createSession();
        send(id, "import", LIST).andExpect(status().isOk());
        var name = "op-" + UUID.randomUUID().toString().substring(0, 8);
        var added = addMember(name, "OPERATOR").andExpect(status().isCreated())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        var operator = login(name, "the-operator-password");

        mvc.perform(post("/sessions/{id}/scans", id).session(operator).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"packageId\": \"101\"}")).andExpect(status().isOk());
        mvc.perform(get("/sessions/{id}", id).session(operator)).andExpect(status().isOk());
        mvc.perform(post("/sessions").session(operator).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/sessions/{id}/finalize", id).session(operator).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(get("/team").session(operator)).andExpect(status().isForbidden());

        // Removed people lose access at once, even with an open session.
        mvc.perform(delete("/team/{id}", JsonPath.<String>read(added, "$.id")).session(manager).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/sessions").session(operator)).andExpect(status().isForbidden());
        mvc.perform(post("/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"" + name + "\", \"password\": \"the-operator-password\"}")).andExpect(status().isUnauthorized());
        addMember(name, "OPERATOR").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("USERNAME_IN_USE"));
    }

    @Test
    void theTeamNeverEndsUpWithoutAManager() throws Exception {
        var me = mvc.perform(get("/me").session(manager)).andExpect(jsonPath("$.role").value("MANAGER"))
                .andReturn().getResponse().getContentAsString();

        mvc.perform(delete("/team/{id}", JsonPath.<String>read(me, "$.id")).session(manager).with(csrf()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("OWN_ACCOUNT"));
        addMember("x", "OPERATOR").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_USERNAME"));
        addMember("valid-name", "ADMIN").andExpect(status().isBadRequest());
    }

    private MockHttpSession login(String username, String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"" + username + "\", \"password\": \"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
    }

    private ResultActions addMember(String username, String role) throws Exception {
        return mvc.perform(post("/team").session(manager).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"" + username + "\", \"password\": \"the-operator-password\", \"role\": \"" + role + "\"}"));
    }

    private String createSession() throws Exception {
        var body = mvc.perform(post("/sessions").session(manager).with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.sessionId");
    }

    private ResultActions scan(String id, String packageId) throws Exception {
        return send(id, "scans", "{\"packageId\": \"" + packageId + "\"}");
    }

    private ResultActions send(String id, String action, String json) throws Exception {
        return mvc.perform(post("/sessions/{id}/" + action, id).session(manager).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static final class Pool implements AutoCloseable {
        private final java.util.concurrent.ExecutorService executor = Executors.newFixedThreadPool(2);

        @Override
        public void close() {
            executor.shutdownNow();
        }
    }
}
