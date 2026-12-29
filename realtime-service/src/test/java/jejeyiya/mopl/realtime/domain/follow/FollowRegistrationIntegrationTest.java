package jejeyiya.mopl.realtime.domain.follow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import jejeyiya.mopl.realtime.domain.follow.repository.FollowRepository;
import jejeyiya.mopl.realtime.global.client.UserServiceClient;
import jejeyiya.mopl.realtime.global.client.UserServiceUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.BearerTokenErrorCodes;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Bearer 인증을 거친 팔로우 등록의 HTTP 응답과 영속화를 검증합니다.
 */
@SpringBootTest
@AutoConfigureMockMvc
class FollowRegistrationIntegrationTest {

    private static final String ACCESS_TOKEN = "test-access-token";

    private final MockMvc mvc;
    private final FollowRepository followRepository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private UserServiceClient userServiceClient;

    @Autowired
    FollowRegistrationIntegrationTest(MockMvc mvc, FollowRepository followRepository) {
        this.mvc = mvc;
        this.followRepository = followRepository;
    }

    @Test
    void 인증된_사용자를_팔로워로_저장하고_생성된_관계를_반환한다() throws Exception {
        // given
        var followerId = UUID.randomUUID();
        var followeeId = UUID.randomUUID();
        var otherUserId = UUID.randomUUID();
        givenTokenSubject(followerId.toString());
        given(userServiceClient.exists(followeeId, ACCESS_TOKEN)).willReturn(true);
        var body = """
                {"followeeId":"%s","followerId":"%s"}
                """.formatted(followeeId, otherUserId);

        // when
        var result = mvc.perform(authenticatedRequest(body));

        // then
        result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.followerId").value(followerId.toString()))
                .andExpect(jsonPath("$.followeeId").value(followeeId.toString()));
        assertThat(followRepository.findAll())
                .anySatisfy(follow -> {
                    assertThat(follow.getFollowerId()).isEqualTo(followerId);
                    assertThat(follow.getFolloweeId()).isEqualTo(followeeId);
                });
    }

    @Test
    void 같은_사용자를_다시_팔로우하면_관계가_한_건만_남는다() throws Exception {
        // given
        var followerId = UUID.randomUUID();
        var followeeId = UUID.randomUUID();
        givenTokenSubject(followerId.toString());
        given(userServiceClient.exists(followeeId, ACCESS_TOKEN)).willReturn(true);
        var body = "{\"followeeId\":\"%s\"}".formatted(followeeId);
        mvc.perform(authenticatedRequest(body)).andExpect(status().isCreated());

        // when
        var result = mvc.perform(authenticatedRequest(body));

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.exceptionName").value("DUPLICATE_FOLLOW"));
        assertThat(followRepository.findAll())
                .filteredOn(follow -> follow.getFollowerId().equals(followerId))
                .hasSize(1);
    }

    @Test
    void 자신을_팔로우할_수_없다() throws Exception {
        // given
        var followerId = UUID.randomUUID();
        givenTokenSubject(followerId.toString());

        // when
        var result = mvc.perform(authenticatedRequest("{\"followeeId\":\"%s\"}".formatted(followerId)));

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.exceptionName").value("SELF_FOLLOW"));
        assertThat(followRepository.findAll()).noneMatch(follow -> follow.getFollowerId().equals(followerId));
    }

    @Test
    void 팔로우_대상_ID가_누락되면_요청을_거절한다() throws Exception {
        // given
        givenTokenSubject(UUID.randomUUID().toString());

        // when
        var result = mvc.perform(authenticatedRequest("{}"));

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.exceptionName").value("INVALID_INPUT_VALUE"));
    }

    @Test
    void 토큰이_없으면_인증_오류를_반환한다() throws Exception {
        // given
        var request = post("/api/follows").contentType(MediaType.APPLICATION_JSON)
                .content("{\"followeeId\":\"%s\"}".formatted(UUID.randomUUID()));

        // when
        var result = mvc.perform(request);

        // then
        result.andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                .andExpect(jsonPath("$.exceptionName").value("UNAUTHORIZED"));
    }

    @Test
    void 토큰_주체가_사용자_UUID가_아니면_인증_오류를_반환한다() throws Exception {
        // given
        givenTokenSubject("not-a-user-uuid");

        // when
        var result = mvc.perform(authenticatedRequest("{\"followeeId\":\"%s\"}".formatted(UUID.randomUUID())));

        // then
        result.andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer error=\"invalid_token\"")))
                .andExpect(jsonPath("$.exceptionName").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("유효한 액세스 토큰이 필요합니다."));
    }

    @Test
    void 존재하지_않는_사용자는_팔로우할_수_없다() throws Exception {
        // given
        var followerId = UUID.randomUUID();
        var followeeId = UUID.randomUUID();
        givenTokenSubject(followerId.toString());
        given(userServiceClient.exists(followeeId, ACCESS_TOKEN)).willReturn(false);

        // when
        var result = mvc.perform(authenticatedRequest("{\"followeeId\":\"%s\"}".formatted(followeeId)));

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.exceptionName").value("FOLLOWEE_NOT_FOUND"));
        assertThat(followRepository.findAll()).noneMatch(follow -> follow.getFollowerId().equals(followerId));
    }

    @Test
    void 사용자_서비스를_호출할_수_없으면_관계를_저장하지_않는다() throws Exception {
        // given
        var followerId = UUID.randomUUID();
        var followeeId = UUID.randomUUID();
        givenTokenSubject(followerId.toString());
        given(userServiceClient.exists(followeeId, ACCESS_TOKEN))
                .willThrow(UserServiceUnavailableException.from(HttpStatus.INTERNAL_SERVER_ERROR));

        // when
        var result = mvc.perform(authenticatedRequest("{\"followeeId\":\"%s\"}".formatted(followeeId)));

        // then
        result.andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.exceptionName").value("USER_SERVICE_UNAVAILABLE"));
        assertThat(followRepository.findAll()).noneMatch(follow -> follow.getFollowerId().equals(followerId));
    }

    @Test
    void 사용자_서비스에서_토큰이_만료되면_인증_오류를_반환한다() throws Exception {
        // given
        var followerId = UUID.randomUUID();
        var followeeId = UUID.randomUUID();
        givenTokenSubject(followerId.toString());
        given(userServiceClient.exists(followeeId, ACCESS_TOKEN))
                .willThrow(new OAuth2AuthenticationException(new OAuth2Error(BearerTokenErrorCodes.INVALID_TOKEN),
                        "사용자 서비스가 액세스 토큰을 거부했습니다."));

        // when
        var result = mvc.perform(authenticatedRequest("{\"followeeId\":\"%s\"}".formatted(followeeId)));

        // then
        result.andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer error=\"invalid_token\"")))
                .andExpect(jsonPath("$.exceptionName").value("UNAUTHORIZED"));
        assertThat(followRepository.findAll()).noneMatch(follow -> follow.getFollowerId().equals(followerId));
    }

    @Test
    void 유효한_JWT로_OpenAPI_문서를_가져올_수_있다() throws Exception {
        // given
        givenTokenSubject(UUID.randomUUID().toString());

        // when
        var result = mvc.perform(get("/v3/api-docs").header(HttpHeaders.AUTHORIZATION, "Bearer " + ACCESS_TOKEN));

        // then
        result.andExpect(status().isOk()).andExpect(jsonPath("$.openapi").exists());
    }

    private void givenTokenSubject(String subject) {
        given(jwtDecoder.decode(ACCESS_TOKEN)).willReturn(Jwt.withTokenValue(ACCESS_TOKEN)
                .header("alg", "RS256")
                .subject(subject)
                .build());
    }

    private MockHttpServletRequestBuilder authenticatedRequest(String body) {
        return post("/api/follows").header(HttpHeaders.AUTHORIZATION, "Bearer " + ACCESS_TOKEN)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }
}
