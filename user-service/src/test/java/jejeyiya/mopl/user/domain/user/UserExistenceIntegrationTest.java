package jejeyiya.mopl.user.domain.user;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import jejeyiya.mopl.user.domain.user.entity.User;
import jejeyiya.mopl.user.domain.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * 사용자 존재 확인의 인증과 DB 조회 결과를 검증합니다.
 */
@SpringBootTest(properties = "MOPL_JWT_SECRET=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=")
@AutoConfigureMockMvc
@Transactional
class UserExistenceIntegrationTest {

    private static final String ACCESS_TOKEN = "test-access-token";

    private final MockMvc mvc;
    private final UserRepository userRepository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Autowired
    UserExistenceIntegrationTest(MockMvc mvc, UserRepository userRepository) {
        this.mvc = mvc;
        this.userRepository = userRepository;
    }

    @Test
    void 존재하는_사용자는_본문_없이_성공을_반환한다() throws Exception {
        // given
        var user = userRepository.saveAndFlush(User.create("대상", "target@example.test", "test-hash"));
        givenAccessToken();

        // when
        var result = mvc.perform(head("/api/users/{userId}", user.getId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + ACCESS_TOKEN));

        // then
        result.andExpect(status().isOk()).andExpect(content().string(""));
    }

    @Test
    void 존재하지_않는_사용자는_찾을_수_없음으로_응답한다() throws Exception {
        // given
        var userId = UUID.randomUUID();
        givenAccessToken();

        // when
        var result = mvc.perform(head("/api/users/{userId}", userId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + ACCESS_TOKEN));

        // then
        result.andExpect(status().isNotFound());
    }

    @Test
    void 인증되지_않은_요청은_사용자_존재를_조회할_수_없다() throws Exception {
        // given
        var userId = UUID.randomUUID();

        // when
        var result = mvc.perform(head("/api/users/{userId}", userId));

        // then
        result.andExpect(status().isUnauthorized());
    }

    @Test
    void 거절된_토큰은_Bearer_오류_코드를_반환한다() throws Exception {
        // given
        var userId = UUID.randomUUID();
        given(jwtDecoder.decode(ACCESS_TOKEN)).willThrow(new BadJwtException("액세스 토큰이 만료되었습니다."));

        // when
        var result = mvc.perform(head("/api/users/{userId}", userId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + ACCESS_TOKEN));

        // then
        result.andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer error=\"invalid_token\"")));
    }

    private void givenAccessToken() {
        given(jwtDecoder.decode(ACCESS_TOKEN)).willReturn(Jwt.withTokenValue(ACCESS_TOKEN)
                .header("alg", "RS256")
                .subject(UUID.randomUUID().toString())
                .build());
    }
}
