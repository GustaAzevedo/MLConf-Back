package com.mlconf.adapters.in.rest;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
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

    @Test
    void checksPackagesFromImportToFinalize() throws Exception {
        var id = createSession();
        send(id, "import", LIST)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].issueCategory").value("DAMAGED_PRODUCT"));

        scan(id, "101").andExpect(status().isOk()).andExpect(jsonPath("$.items[0].state").value("CONFIRMED"));
        scan(id, "101").andExpect(status().isOk());
        scan(id, "999").andExpect(status().isOk()).andExpect(jsonPath("$.extras", contains("999")));

        send(id, "finalize", "").andExpect(status().isOk());

        mvc.perform(get("/sessions/{id}", id))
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
        scan(id, "101").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DOMAIN_RULE_VIOLATION"));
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

        mvc.perform(get("/sessions/{id}", "not-a-uuid")).andExpect(status().isBadRequest());
        mvc.perform(get("/sessions/{id}", UUID.randomUUID())).andExpect(status().isNotFound());
        mvc.perform(get("/unknown")).andExpect(status().isNotFound());
        mvc.perform(get("/sessions")).andExpect(status().isMethodNotAllowed());
        mvc.perform(get("/sessions/{id}", id)).andExpect(jsonPath("$.items", empty()));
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

            mvc.perform(get("/sessions/{id}", id))
                    .andExpect(jsonPath("$.items[0].state").value(scanStatus == 200 ? "CONFIRMED" : "MISSING"));
        }
    }

    private String createSession() throws Exception {
        var body = mvc.perform(post("/sessions"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.sessionId");
    }

    private ResultActions scan(String id, String packageId) throws Exception {
        return send(id, "scans", "{\"packageId\": \"" + packageId + "\"}");
    }

    private ResultActions send(String id, String action, String json) throws Exception {
        return mvc.perform(post("/sessions/{id}/" + action, id).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static final class Pool implements AutoCloseable {
        private final java.util.concurrent.ExecutorService executor = Executors.newFixedThreadPool(2);

        @Override
        public void close() {
            executor.shutdownNow();
        }
    }
}
