package jejeyiya.mopl.realtime.global.config;

import java.net.http.HttpClient;
import java.time.Duration;
import jejeyiya.mopl.realtime.global.client.UserServiceClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
class UserServiceClientConfig {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(3);

    /**
     * 조회의 연결과 응답 대기 시간을 제한하고 지정된 사용자 서비스로만 JWT를 전달합니다.
     */
    @Bean
    UserServiceClient userServiceClient(@Value("${mopl.user-service.base-url}") String baseUrl) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(READ_TIMEOUT);
        return UserServiceClient.from(RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build());
    }
}
