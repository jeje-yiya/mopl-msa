package jejeyiya.mopl.content.content.external.tmdb;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class TmdbConfig {

    @Bean
    public RestClient tmdbRestClient(
        @Value("${mopl.external.tmdb.base-url}") String baseUrl,
        @Value("${mopl.external.tmdb.access-token}") String accessToken
    ) {
        HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

        JdkClientHttpRequestFactory factory =
            new JdkClientHttpRequestFactory(httpClient);

        factory.setReadTimeout(Duration.ofSeconds(10));

        return RestClient.builder()
            .baseUrl(baseUrl)
            .requestFactory(factory)
            .defaultHeaders(headers -> {
                headers.setAccept(java.util.List.of(MediaType.APPLICATION_JSON));

                if (!accessToken.isBlank()) {
                    headers.setBearerAuth(accessToken);
                }
            })
            .build();
    }
}
