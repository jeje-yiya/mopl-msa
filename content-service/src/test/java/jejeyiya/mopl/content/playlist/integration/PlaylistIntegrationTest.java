package jejeyiya.mopl.content.playlist.integration;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import jejeyiya.mopl.content.domain.playlist.dto.request.PlaylistCreateRequest;
import jejeyiya.mopl.content.domain.playlist.entity.Playlist;
import jejeyiya.mopl.content.domain.playlist.repository.PlaylistRepository;
import jejeyiya.mopl.content.integration.user.dto.UserSummary;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("플레이리스트 생성 통합 테스트")
class PlaylistIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Autowired
    private PlaylistRepository playlistRepository;

    @Autowired
    private EntityManager entityManager;

    private final PlaylistCreateRequest createRequest = new PlaylistCreateRequest("보고 싶은 영화", "이번 주에 볼 것 모음");
    private final UserSummary owner = new UserSummary(UUID.randomUUID(), "우디", null);

    @Test
    @DisplayName("제목과 설명만 전달하더라도 코드 포인트 상한까지 요청한 그대로 플레이리스트를 생성한다.")
    void 제목과_설명만으로_플레이리스트_생성() throws Exception {
        String title = " " + "🎬".repeat(148) + " ";
        String description = "가".repeat(499) + "🎥";

        mockMvc.perform(withCsrf(post("/api/playlists"))
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new PlaylistCreateRequest(title, description))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.owner.userId").value(owner.userId().toString()))
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.description").value(description));
    }

    @Test
    @DisplayName("요청 본문의 소유자 ID와 관계없이 인증된 사용자의 소유로 플레이리스트를 저장한 뒤 201을 반환한다.")
    void 인증된_사용자의_소유로_플레이리스트_저장() throws Exception {
        byte[] response = mockMvc.perform(withCsrf(requestWithOwnerId()).header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.owner.userId").value(owner.userId().toString()))
                .andExpect(jsonPath("$.owner.name").value(owner.name()))
                .andExpect(jsonPath("$.title").value(createRequest.title()))
                .andExpect(jsonPath("$.description").value(createRequest.description()))
                .andExpect(jsonPath("$.updatedAt").isNotEmpty())
                .andExpect(jsonPath("$.contents").isArray())
                .andExpect(jsonPath("$.contents").isEmpty())
                .andExpect(jsonPath("$.subscriberCount").value(0))
                .andExpect(jsonPath("$.subscribedByMe").value(false))
                .andReturn().getResponse().getContentAsByteArray();

        entityManager.flush();
        entityManager.clear();

        Playlist saved = playlistRepository.findById(UUID.fromString(objectMapper.readTree(response).get("id").asString())).orElseThrow();
        assertThat(saved.getOwnerId()).isEqualTo(owner.userId());
        assertThat(saved.getTitle()).isEqualTo(createRequest.title());
        assertThat(saved.getDescription()).isEqualTo(createRequest.description());
    }

    @ParameterizedTest(name = "유효한 CSRF 토큰 포함 여부 = {0}")
    @ValueSource(booleans = {false, true})
    @DisplayName("인증 정보가 없으면 CSRF 토큰 유무와 관계없이 401을 반환하고 저장하지 않는다.")
    void 인증_정보_누락(boolean includeCsrf) throws Exception {
        long before = playlistRepository.count();
        MockHttpServletRequestBuilder request = requestWithOwnerId();
        if (includeCsrf) {
            withCsrf(request);
        }

        mockMvc.perform(request)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.exceptionName").value("Unauthorized"));

        assertThat(playlistRepository.count()).isEqualTo(before);
    }

    @Test
    @DisplayName("인증 후 CSRF 토큰이 일치하지 않으면 400을 반환하고 저장하지 않는다.")
    void CSRF_토큰_불일치() throws Exception {
        long before = playlistRepository.count();

        mockMvc.perform(requestWithOwnerId()
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .cookie(new Cookie("XSRF-TOKEN", "token"))
                        .header("X-XSRF-TOKEN", "other"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.exceptionName").value("InvalidCsrfToken"));

        assertThat(playlistRepository.count()).isEqualTo(before);
    }

    private String bearerToken() {
        String token = "playlist-test-token";
        Jwt jwt = Jwt.withTokenValue(token)
                .header("alg", "RS256")
                .subject(owner.userId().toString())
                .claim("name", owner.name())
                .build();
        given(jwtDecoder.decode(token)).willReturn(jwt);
        return "Bearer " + token;
    }

    private MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder request) {
        String csrf = UUID.randomUUID().toString();
        return request.cookie(new Cookie("XSRF-TOKEN", csrf)).header("X-XSRF-TOKEN", csrf);
    }

    private MockHttpServletRequestBuilder requestWithOwnerId() {
        return post("/api/playlists")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(Map.of(
                        "title", createRequest.title(),
                        "description", createRequest.description(),
                        "ownerId", UUID.randomUUID()
                )));
    }
}
