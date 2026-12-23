package jejeyiya.mopl.realtime.client.user;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;
import jejeyiya.mopl.realtime.domain.conversation.dto.response.ConversationDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class UserServiceClient {

    private final RestClient client;

    UserServiceClient(@Value("${mopl.user-service.base-url}") URI baseUrl) {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(5));
        client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    public ConversationDto.UserSummary findUser(UUID id, String accessToken) {
        try {
            var profile = client.get().uri("/api/users/{id}", id)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve().body(UserProfile.class);
            if (profile == null || !id.equals(profile.id()) || profile.name() == null) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "사용자 서비스 응답이 올바르지 않습니다.");
            }
            return new ConversationDto.UserSummary(profile.id(), profile.name(), profile.profileImageUrl());
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "대화 상대를 찾을 수 없습니다.");
            }
            if (ex.getStatusCode().value() == 401) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "인증이 필요합니다.");
            }
            throw unavailable(ex);
        } catch (RestClientException ex) {
            throw unavailable(ex);
        }
    }

    private ResponseStatusException unavailable(RestClientException cause) {
        return new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "사용자 정보를 조회할 수 없습니다.", cause);
    }

    private record UserProfile(UUID id, String name, String profileImageUrl) {}
}
