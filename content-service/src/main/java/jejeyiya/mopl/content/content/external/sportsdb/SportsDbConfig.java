package jejeyiya.mopl.content.content.external.sportsdb;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class SportsDbConfig {

    @Bean
    public RestClient sportsDbRestClient(
        @Value("${mopl.external.sportsdb.base-url}") String baseUrl,
        @Value("${mopl.external.sportsdb.api-key}") String apiKey
    ) {
        HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

        JdkClientHttpRequestFactory factory =
            new JdkClientHttpRequestFactory(httpClient);

        factory.setReadTimeout(Duration.ofSeconds(10));

        return RestClient.builder()
            .baseUrl(baseUrl + "/" + apiKey)
            .requestFactory(factory)
            .defaultHeaders(headers ->
                headers.setAccept(java.util.List.of(MediaType.APPLICATION_JSON))
            )
            .build();
    }
}
