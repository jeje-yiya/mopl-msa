package jejeyiya.mopl.realtime.domain.conversation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import jejeyiya.mopl.realtime.domain.conversation.dto.request.ConversationCreateRequest;
import jejeyiya.mopl.realtime.domain.conversation.dto.response.ConversationDto;
import jejeyiya.mopl.realtime.domain.conversation.repository.ConversationRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConversationApiTest {

    private static final UUID ALICE = UUID.fromString("f0000000-0000-4000-8000-000000000001");
    private static final UUID BOB = UUID.fromString("10000000-0000-4000-8000-000000000002");
    private static final UUID MISSING = UUID.fromString("10000000-0000-4000-8000-000000000003");
    private static final UUID UNAVAILABLE = UUID.fromString("10000000-0000-4000-8000-000000000004");
    private static final String CSRF = "1bb91a48-7546-4bee-8e65-c1a896a64337";

    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final HttpServer USERS = startUsers();

    @LocalServerPort int port;
    @Autowired ConversationRepository conversations;
    @Autowired ObjectMapper json;
    @MockitoBean JwtDecoder decoder;

    @DynamicPropertySource
    static void userServiceUrl(DynamicPropertyRegistry registry) {
        registry.add("mopl.user-service.base-url", () -> "http://127.0.0.1:" + USERS.getAddress().getPort());
    }

    @AfterAll
    static void stopUserService() {
        USERS.stop(0);
    }

    @BeforeEach
    void setUp() {
        conversations.deleteAll();
        for (UUID user : List.of(ALICE, BOB)) {
            String token = user.toString();
            when(decoder.decode(token)).thenReturn(Jwt.withTokenValue(token)
                    .header("alg", "RS256").subject(token).build());
        }
        when(decoder.decode("invalid")).thenThrow(new BadJwtException("Invalid token"));
    }

    @Test
    void createsConversationWithPartnerProfileAndEmptyMessage() throws Exception {
        var response = create(ALICE, BOB);
        assertThat(response.statusCode()).isEqualTo(200);
        JsonNode dto = json.readTree(response.body());
        assertThat(dto.propertyNames()).containsExactlyInAnyOrder("id", "with", "lastestMessage", "hasUnread");
        assertThat(dto.path("with").path("userId").asString()).isEqualTo(BOB.toString());
        assertThat(dto.path("with").path("name").asString()).isEqualTo("Bob");
        assertThat(dto.path("with").path("profileImageUrl").asString()).isEqualTo("https://example.org/bob.png");
        assertThat(dto.get("lastestMessage").isNull()).isTrue();
        assertThat(dto.path("hasUnread").isBoolean()).isTrue();
        assertThat(dto.path("hasUnread").asBoolean()).isFalse();
        assertThat(conversations.findById(UUID.fromString(dto.path("id").asString()))).isPresent();
    }

    @Test
    void enforcesUniquePairForConcurrentOppositeRequestsAndRetry() throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        try {
            var jobs = List.<Callable<Integer>>of(() -> create(ALICE, BOB).statusCode(),
                    () -> create(BOB, ALICE).statusCode());
            var results = pool.invokeAll(jobs);
            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(200, 400);
        } finally {
            pool.shutdownNow();
        }
        assertError(create(ALICE, BOB), 400);
        assertThat(conversations.count()).isOne();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"withUserId\":null}", "{\"withUserId\":\"invalid\"}", "{", ""})
    void rejectsInvalidBody(String body) throws Exception {
        assertError(post(ALICE.toString(), body, CSRF), 400);
        assertThat(conversations.count()).isZero();
    }

    @Test
    void rejectsSelfAndUnknownUserAndRollsBackOnUpstreamFailure() throws Exception {
        assertError(create(ALICE, ALICE), 400);
        assertError(create(ALICE, MISSING), 400);
        assertError(create(ALICE, UNAVAILABLE), 500);
        assertThat(conversations.count()).isZero();
    }

    @Test
    void requiresBearerAndMatchingCsrfTokens() throws Exception {
        String body = requestBody(BOB);
        assertError(post(null, body, null), 401);
        assertError(post("invalid", body, CSRF), 401);
        assertError(post(ALICE.toString(), body, null), 400);
        assertError(post(ALICE.toString(), body, "different-token"), 400);
        assertThat(conversations.count()).isZero();
    }

    @Test
    void publishesCreateContractInLocalOpenApi() throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/v3/api-docs"))
                .header("Authorization", "Bearer " + ALICE).build();
        var response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        var document = json.readTree(response.body());
        var operation = document.at("/paths/~1api~1conversations/post");
        assertThat(operation.path("responses").propertyNames()).contains("200", "400", "401", "500");
        assertThat(operation.at("/requestBody/content/application~1json/schema/$ref").asString())
                .endsWith("/ConversationCreateRequest");
        assertThat(operation.at("/responses/200/content/application~1json/schema/$ref").asString())
                .endsWith("/ConversationDto");
        var security = operation.has("security") ? operation.path("security") : document.path("security");
        assertThat(security.size()).isOne();
        assertThat(security.get(0).propertyNames()).containsExactlyInAnyOrder("BearerAuth", "CsrfToken");
    }

    private void assertError(HttpResponse<String> response, int status) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
        JsonNode error = json.readTree(response.body());
        assertThat(error.path("exceptionName").asString()).isNotBlank();
        assertThat(error.path("message").asString()).isNotBlank();
    }

    private HttpResponse<String> create(UUID requester, UUID partner) throws Exception {
        return post(requester.toString(), requestBody(partner), CSRF);
    }

    private String requestBody(UUID partner) {
        return "{\"withUserId\":\"" + partner + "\"}";
    }

    private HttpResponse<String> post(String token, String body, String csrfHeader) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/conversations"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (csrfHeader != null) {
            builder.header("Cookie", "XSRF-TOKEN=" + CSRF).header("X-XSRF-TOKEN", csrfHeader);
        }
        return HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static HttpServer startUsers() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/api/users/", exchange -> {
                String id = exchange.getRequestURI().getPath().substring("/api/users/".length());
                String auth = exchange.getRequestHeaders().getFirst("Authorization");
                String expectedToken = id.equals(ALICE.toString()) ? BOB.toString() : ALICE.toString();
                int status = 200;
                if (!("Bearer " + expectedToken).equals(auth) || !"GET".equals(exchange.getRequestMethod())) {
                    status = 401;
                } else if (id.equals(MISSING.toString())) {
                    status = 404;
                } else if (id.equals(UNAVAILABLE.toString())) {
                    status = 503;
                }
                String name = id.equals(BOB.toString()) ? "Bob" : "Alice";
                String profile = """
                        {"id":"%s","name":"%s","profileImageUrl":"https://example.org/bob.png","email":"hidden@example.org"}
                        """.formatted(id, name);
                byte[] payload = profile.getBytes(StandardCharsets.UTF_8);
                try (exchange) {
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    exchange.sendResponseHeaders(status, payload.length);
                    exchange.getResponseBody().write(payload);
                }
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
