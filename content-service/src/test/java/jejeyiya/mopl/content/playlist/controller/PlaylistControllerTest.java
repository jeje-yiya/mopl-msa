package jejeyiya.mopl.content.playlist.controller;

import jejeyiya.mopl.content.domain.playlist.controller.PlaylistController;
import jejeyiya.mopl.content.domain.playlist.dto.request.PlaylistCreateRequest;
import jejeyiya.mopl.content.domain.playlist.dto.response.PlaylistDto;
import jejeyiya.mopl.content.domain.playlist.service.PlaylistService;
import jejeyiya.mopl.content.global.exception.GlobalExceptionHandler;
import jejeyiya.mopl.content.integration.user.dto.UserSummary;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("플레이리스트 컨트롤러 테스트")
@ExtendWith(MockitoExtension.class)
class PlaylistControllerTest {

    @Mock
    private PlaylistService playlistService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final UserSummary owner = new UserSummary(UUID.randomUUID(), "우디", null);

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(owner, null, List.of()));

        mockMvc = MockMvcBuilders.standaloneSetup(new PlaylistController(playlistService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("요청한 제목과 설명으로 플레이리스트를 생성하고 201 응답을 반환한다.")
    void 플레이리스트_생성() throws Exception {
        // given
        UUID id = UUID.randomUUID();
        PlaylistCreateRequest request = new PlaylistCreateRequest("나만의 영화 2026", "2026 최고의 영화들만 모아놓은 플레이리스트");
        LocalDateTime updatedAt = LocalDateTime.of(2026, 12, 25, 15, 0);
        PlaylistDto response = new PlaylistDto(id, owner, request.title(), request.description(), updatedAt, 0L, false, List.of());
        given(playlistService.create(request, owner)).willReturn(response);

        // when & then
        mockMvc.perform(post("/api/playlists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.owner.userId").value(owner.userId().toString()))
                .andExpect(jsonPath("$.owner.name").value(owner.name()))
                .andExpect(jsonPath("$.title").value(request.title()))
                .andExpect(jsonPath("$.description").value(request.description()))
                .andExpect(jsonPath("$.updatedAt").value("2026-12-25T15:00:00"))
                .andExpect(jsonPath("$.subscriberCount").value(0))
                .andExpect(jsonPath("$.subscribedByMe").value(false))
                .andExpect(jsonPath("$.contents").isArray())
                .andExpect(jsonPath("$.contents").isEmpty());

        then(playlistService).should().create(request, owner);
    }

    @Test
    @DisplayName("제목과 설명이 공백이면 플레이리스트를 생성하지 않고 400 응답을 반환한다.")
    void 제목_설명_요청_검증_실패() throws Exception {
        // given
        PlaylistCreateRequest request = new PlaylistCreateRequest("   ", "   ");

        // when & then
        mockMvc.perform(post("/api/playlists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.exceptionName").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.message").value("입력값이 올바르지 않습니다."))
                .andExpect(jsonPath("$.details.title").value("제목은 필수값입니다."))
                .andExpect(jsonPath("$.details.description").value("설명은 필수값입니다."));

        then(playlistService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("제목과 설명이 최대 길이를 초과하면 플레이리스트를 생성하지 않고 400 응답을 반환한다.")
    void 제목_설명_요청_길이_검증_실패() throws Exception {
        // given
        PlaylistCreateRequest request = new PlaylistCreateRequest("a".repeat(151), "가".repeat(501));

        // when & then
        mockMvc.perform(post("/api/playlists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.exceptionName").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.message").value("입력값이 올바르지 않습니다."))
                .andExpect(jsonPath("$.details.title").value("제목은 최대 150자까지 입력 가능합니다."))
                .andExpect(jsonPath("$.details.description").value("설명은 최대 500자까지 입력 가능합니다."));

        then(playlistService).shouldHaveNoInteractions();
    }
}
