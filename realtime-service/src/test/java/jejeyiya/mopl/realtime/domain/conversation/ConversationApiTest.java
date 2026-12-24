package jejeyiya.mopl.realtime.domain.conversation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.twice;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import jejeyiya.mopl.realtime.domain.conversation.repository.ConversationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = "spring.datasource.url=${SPRING_DATASOURCE_URL:jdbc:h2:mem:conversation_api}")
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "test"})
class ConversationApiTest {

    private static final UUID ALICE = UUID.fromString("f0000000-0000-4000-8000-000000000001");
    private static final UUID BOB = UUID.fromString("10000000-0000-4000-8000-000000000002");
    private static final UUID MISSING = UUID.fromString("10000000-0000-4000-8000-000000000003");
    private static final UUID UNAVAILABLE = UUID.fromString("10000000-0000-4000-8000-000000000004");
    private static final String CSRF = "1bb91a48-7546-4bee-8e65-c1a896a64337";

    private static MockRestServiceServer users;
    @TestBean(methodName = "stubUserService") RestClient userRestClient;

    @Autowired MockMvc mvc;
    @Autowired ConversationRepository conversations;
    @Autowired ObjectMapper json;
    @MockitoBean JwtDecoder decoder;

    static RestClient stubUserService() {
        var builder = RestClient.builder().baseUrl("http://user-service");
        users = MockRestServiceServer.bindTo(builder).ignoreExpectOrder(true).build();
        return builder.build();
    }

    @AfterEach
    void verifyUserRequests() {
        users.verify();
    }

    @BeforeEach
    void setUp() {
        users.reset();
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
        expectProfile(ALICE, BOB, once());
        var response = create(ALICE, BOB);
        assertThat(response.getStatus()).isEqualTo(200);
        JsonNode dto = json.readTree(response.getContentAsString());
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
    void preservesJwtScopeAndBearerAuthoritiesDuringRequest() throws Exception {
        String token = ALICE.toString();
        when(decoder.decode(token)).thenReturn(Jwt.withTokenValue(token).header("alg", "RS256")
                .subject(token).claim("scope", "read write").build());
        expectUser(ALICE, BOB, once()).andExpect(request -> {
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            assertThat(authentication.getName()).isEqualTo(token);
            assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                    .containsExactlyInAnyOrder("SCOPE_read", "SCOPE_write", "FACTOR_BEARER");
        }).andRespond(withSuccess("{\"id\":\"" + BOB + "\",\"name\":\"Bob\"}", MediaType.APPLICATION_JSON));
        assertThat(create(ALICE, BOB).getStatus()).isEqualTo(200);
    }

    @Test
    void enforcesUniquePairForConcurrentOppositeRequestsAndRetry() throws Exception {
        expectProfile(ALICE, BOB, twice());
        expectProfile(BOB, ALICE, once());
        var pool = Executors.newFixedThreadPool(2);
        try {
            var jobs = List.<Callable<Integer>>of(() -> create(ALICE, BOB).getStatus(),
                    () -> create(BOB, ALICE).getStatus());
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
        expectUser(ALICE, MISSING, once()).andRespond(withStatus(HttpStatus.NOT_FOUND));
        expectUser(ALICE, UNAVAILABLE, once()).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        assertError(create(ALICE, ALICE), 400);
        assertError(create(ALICE, MISSING), 400);
        assertError(create(ALICE, UNAVAILABLE), 500);
        assertThat(conversations.count()).isZero();
    }

    @Test
    void requiresBearerAndMatchingCsrfTokens() throws Exception {
        String body = requestBody(BOB);
        assertUnauthorized(post(null, body, null));
        assertUnauthorized(post(null, body, CSRF));
        assertUnauthorized(post("invalid", body, CSRF));
        when(decoder.decode("bad-sub")).thenReturn(Jwt.withTokenValue("bad-sub")
                .header("alg", "RS256").subject("1-1-1-1-1").build());
        assertUnauthorized(post("bad-sub", body, CSRF));
        assertError(post(ALICE.toString(), body, null), 400);
        assertError(post(ALICE.toString(), body, "different-token"), 400);
        assertThat(conversations.count()).isZero();
    }

    @Test
    void servesSwaggerUiAndItsAssetsWithoutBearerInDev() throws Exception {
        mvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui/swagger-ui-bundle.js")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk());
    }

    @Test
    void publishesCreateContractInLocalOpenApi() throws Exception {
        var response = mvc.perform(get("/v3/api-docs")).andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(200);
        var document = json.readTree(response.getContentAsString());
        var operation = document.at("/paths/~1api~1conversations/post");
        assertThat(operation.path("responses").propertyNames()).contains("200", "400", "401", "500");
        assertThat(operation.at("/requestBody/content/application~1json/schema/$ref").asString())
                .endsWith("/ConversationCreateRequest");
        assertThat(operation.at("/responses/200/content/application~1json/schema/$ref").asString())
                .endsWith("/ConversationDto");
        var schemes = document.at("/components/securitySchemes");
        assertThat(schemes.at("/BearerAuth/type").asString()).isEqualTo("http");
        assertThat(schemes.at("/BearerAuth/scheme").asString()).isEqualTo("bearer");
        assertThat(schemes.at("/BearerAuth/bearerFormat").asString()).isEqualTo("JWT");
        assertThat(schemes.at("/CsrfToken/type").asString()).isEqualTo("apiKey");
        assertThat(schemes.at("/CsrfToken/in").asString()).isEqualTo("header");
        assertThat(schemes.at("/CsrfToken/name").asString()).isEqualTo("X-XSRF-TOKEN");
        var security = operation.has("security") ? operation.path("security") : document.path("security");
        assertThat(security.size()).isOne();
        assertThat(security.get(0).propertyNames()).containsExactlyInAnyOrder("BearerAuth", "CsrfToken");
    }

    private void assertUnauthorized(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getHeader("WWW-Authenticate")).isEqualTo("Bearer");
        assertThat(json.readTree(response.getContentAsString(StandardCharsets.UTF_8))).isEqualTo(json.readTree("""
                {"exceptionName":"Unauthorized","message":"인증이 필요합니다.","details":{}}
                """));
    }

    private void assertError(MockHttpServletResponse response, int status) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(status);
        JsonNode error = json.readTree(response.getContentAsString());
        assertThat(error.path("exceptionName").asString()).isNotBlank();
        assertThat(error.path("message").asString()).isNotBlank();
    }

    private MockHttpServletResponse create(UUID requester, UUID partner) throws Exception {
        return post(requester.toString(), requestBody(partner), CSRF);
    }

    private String requestBody(UUID partner) {
        return "{\"withUserId\":\"" + partner + "\"}";
    }

    private MockHttpServletResponse post(String token, String body, String csrfHeader) throws Exception {
        var request = MockMvcRequestBuilders.post("/api/conversations").contentType(MediaType.APPLICATION_JSON).content(body);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (csrfHeader != null) {
            request.cookie(new Cookie("XSRF-TOKEN", CSRF)).header("X-XSRF-TOKEN", csrfHeader);
        }
        return mvc.perform(request).andReturn().getResponse();
    }

    private ResponseActions expectUser(UUID requester, UUID partner, ExpectedCount count) {
        return users.expect(count, requestTo("http://user-service/api/users/" + partner))
                .andExpect(method(HttpMethod.GET)).andExpect(header("Authorization", "Bearer " + requester));
    }

    private void expectProfile(UUID requester, UUID partner, ExpectedCount count) {
        String profile = """
                {"id":"%s","name":"Bob","profileImageUrl":"https://example.org/bob.png"}
                """.formatted(partner);
        expectUser(requester, partner, count).andRespond(withSuccess(profile, MediaType.APPLICATION_JSON));
    }
}
