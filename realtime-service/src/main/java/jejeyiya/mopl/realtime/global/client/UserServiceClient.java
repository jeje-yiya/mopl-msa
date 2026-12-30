package jejeyiya.mopl.realtime.global.client;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.server.resource.BearerTokenErrorCodes;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class UserServiceClient {

    private static final Pattern INVALID_BEARER_CHALLENGE = Pattern.compile(
            "^Bearer\\s+(?:realm=\"[^\"]*\",\\s*)?error=\"invalid_token\"(?=\\s*,|\\s*$)", Pattern.CASE_INSENSITIVE);

    private final RestClient restClient;

    public static UserServiceClient from(RestClient restClient) {
        return new UserServiceClient(restClient);
    }

    /**
     * 사용자 존재 확인 응답에서 미등록, Bearer 토큰 거절, 조회 장애를 구분합니다.
     */
    public boolean exists(UUID userId, String accessToken) {

        HttpStatusCode status;

        try {
            status = restClient.head().uri("/api/users/{userId}", userId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .exchange((request, response) -> lookupStatus(response));
        } catch (RestClientException exception) {
            throw UserServiceUnavailableException.from(exception);
        }

        if (status.isSameCodeAs(HttpStatus.OK)) {
            return true;
        }

        if (!status.isSameCodeAs(HttpStatus.NOT_FOUND)) {
            throw UserServiceUnavailableException.from(status);
        }

        return false;
    }

    private HttpStatusCode lookupStatus(ClientHttpResponse response) throws IOException {

        HttpStatusCode status = response.getStatusCode();
        if (status.isSameCodeAs(HttpStatus.UNAUTHORIZED) && response.getHeaders()
                .getOrEmpty(HttpHeaders.WWW_AUTHENTICATE).stream()
                .anyMatch(challenge -> INVALID_BEARER_CHALLENGE.matcher(challenge).find())) {
            throw new OAuth2AuthenticationException(new OAuth2Error(BearerTokenErrorCodes.INVALID_TOKEN),
                    "사용자 서비스가 액세스 토큰을 거부했습니다.");
        }

        return status;
    }
}
