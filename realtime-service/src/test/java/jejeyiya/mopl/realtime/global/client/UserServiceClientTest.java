package jejeyiya.mopl.realtime.global.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import java.net.SocketTimeoutException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.BearerTokenErrorCodes;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * 사용자 존재 조회의 HTTP 요청과 응답 변환을 검증합니다.
 */
class UserServiceClientTest {

    private static final String BASE_URL = "https://user-service.test";
    private static final String ACCESS_TOKEN = "test-access-token";

    private final RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final UserServiceClient client = UserServiceClient.from(builder.build());

    @ParameterizedTest
    @CsvSource({"OK, true", "NOT_FOUND, false"})
    void 인증된_HEAD_응답에서_사용자_존재_여부를_확인한다(HttpStatus status, boolean exists) {
        // given
        var userId = UUID.randomUUID();
        server.expect(requestTo(BASE_URL + "/api/users/" + userId))
                .andExpect(method(HttpMethod.HEAD))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + ACCESS_TOKEN))
                .andRespond(withStatus(status));

        // when
        var result = client.exists(userId, ACCESS_TOKEN);

        // then
        assertThat(result).isEqualTo(exists);
        server.verify();
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"UNAUTHORIZED", "INTERNAL_SERVER_ERROR", "FOUND"})
    void 조회_실패_응답은_서비스_오류로_변환한다(HttpStatus status) {
        // given
        var userId = UUID.randomUUID();
        server.expect(requestTo(BASE_URL + "/api/users/" + userId)).andRespond(withStatus(status));

        // when and then
        assertThatThrownBy(() -> client.exists(userId, ACCESS_TOKEN))
                .isInstanceOf(UserServiceUnavailableException.class)
                .hasMessage("사용자 조회 요청에 HTTP %d 응답이 반환되었습니다.", status.value());
        server.verify();
    }

    @Test
    void 응답_시간_초과는_서비스_오류로_변환한다() {
        // given
        var userId = UUID.randomUUID();
        server.expect(requestTo(BASE_URL + "/api/users/" + userId))
                .andRespond(withException(new SocketTimeoutException()));

        // when and then
        assertThatThrownBy(() -> client.exists(userId, ACCESS_TOKEN))
                .isInstanceOf(UserServiceUnavailableException.class)
                .hasMessage("사용자 서비스 조회 요청에 실패했습니다.");
        server.verify();
    }

    @Test
    void 사용자_서비스의_토큰_거절은_인증_오류로_변환한다() {
        // given
        var userId = UUID.randomUUID();
        server.expect(requestTo(BASE_URL + "/api/users/" + userId))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).header(HttpHeaders.WWW_AUTHENTICATE,
                        "Bearer error=\"invalid_token\", resource_metadata=\""
                                + BASE_URL + "/.well-known/oauth-protected-resource\""));

        // when and then
        assertThatThrownBy(() -> client.exists(userId, ACCESS_TOKEN))
                .hasMessage("사용자 서비스가 액세스 토큰을 거부했습니다.")
                .isInstanceOfSatisfying(OAuth2AuthenticationException.class, exception ->
                        assertThat(exception.getError().getErrorCode()).isEqualTo(BearerTokenErrorCodes.INVALID_TOKEN));
        server.verify();
    }
}
