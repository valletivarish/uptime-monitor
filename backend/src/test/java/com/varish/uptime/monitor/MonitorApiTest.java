package com.varish.uptime.monitor;

import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;
import com.varish.uptime.check.CheckService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class MonitorApiTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection(name = "redis")
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    @Autowired
    MockMvc mockMvc;

    @Autowired
    CheckService checkService;

    // A tiny local site whose /health returns whatever status we set, plus a fake Slack webhook.
    HttpServer site;
    AtomicInteger healthStatus = new AtomicInteger(200);
    List<String> webhookBodies = new CopyOnWriteArrayList<>();

    @BeforeEach
    void startSite() throws Exception {
        site = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        site.createContext("/health", exchange -> {
            exchange.sendResponseHeaders(healthStatus.get(), -1);
            exchange.close();
        });
        site.createContext("/hook", exchange -> {
            webhookBodies.add(new String(exchange.getRequestBody().readAllBytes()));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        site.start();
    }

    @AfterEach
    void stopSite() {
        site.stop(0);
    }

    @Test
    void teamCannotSeeAnotherTeamsMonitor() throws Exception {
        String tokenA = register("Team A");
        String tokenB = register("Team B");
        long id = createMonitor(tokenA, "https://example.com");

        mockMvc.perform(get("/api/monitors/" + id).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/monitors/" + id).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mockMvc.perform(get("/api/monitors/" + id))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void failuresOpenAnIncidentAndRecoveryResolvesIt() throws Exception {
        String token = register("Flaky Corp");
        String base = "http://localhost:" + site.getAddress().getPort();
        long id = createMonitor(token, base + "/health", base + "/hook");

        healthStatus.set(500);
        checkService.runCheck(id);
        monitorShould(token, id, "PENDING");

        checkService.runCheck(id);
        monitorShould(token, id, "DOWN");
        mockMvc.perform(get("/api/monitors/" + id + "/incidents").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].cause").value("Expected status 200 but got 500"))
                .andExpect(jsonPath("$[0].resolvedAt").value(nullValue()));

        healthStatus.set(200);
        checkService.runCheck(id);
        monitorShould(token, id, "UP");
        mockMvc.perform(get("/api/monitors/" + id + "/incidents").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].resolvedAt").value(notNullValue()));

        mockMvc.perform(get("/api/monitors/" + id + "/checks").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$", hasSize(3)));
        assertThat(webhookBodies).hasSize(2);
        assertThat(webhookBodies.get(0)).contains("is DOWN");
        assertThat(webhookBodies.get(1)).contains("is back UP");
    }

    @Test
    void publicStatusPageNeedsNoLogin() throws Exception {
        String body = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("Public Co", "public-" + UUID.randomUUID() + "@example.com")))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.token");
        String slug = JsonPath.read(body, "$.teamSlug");
        createMonitor(token, "https://example.com");

        mockMvc.perform(get("/api/public/status/" + slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teamName").value("Public Co"))
                .andExpect(jsonPath("$.monitors", hasSize(1)))
                .andExpect(jsonPath("$.monitors[0].status").value("PENDING"));
        mockMvc.perform(get("/api/public/status/no-such-team"))
                .andExpect(status().isNotFound());
    }

    private void monitorShould(String token, long id, String expectedStatus) throws Exception {
        mockMvc.perform(get("/api/monitors/" + id).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.status").value(expectedStatus));
    }

    private String register(String teamName) throws Exception {
        String body = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(teamName, UUID.randomUUID() + "@example.com")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private long createMonitor(String token, String url) throws Exception {
        return createMonitor(token, url, null);
    }

    private long createMonitor(String token, String url, String webhookUrl) throws Exception {
        String json = """
                {"name": "Test site", "url": "%s", "method": "GET", "intervalSeconds": 30,
                 "timeoutMs": 2000, "alertWebhookUrl": %s}
                """.formatted(url, webhookUrl == null ? "null" : "\"" + webhookUrl + "\"");
        String body = mockMvc.perform(post("/api/monitors")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private static String registerJson(String teamName, String email) {
        return """
                {"teamName": "%s", "email": "%s", "password": "password123"}
                """.formatted(teamName, email);
    }
}
