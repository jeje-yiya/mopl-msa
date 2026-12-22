package jejeyiya.mopl.content.content.external.sportsdb;

import jejeyiya.mopl.content.content.dto.ExternalContentCandidate;
import jejeyiya.mopl.content.content.entity.ContentSource;
import jejeyiya.mopl.content.content.entity.ContentType;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SportsDbClientTest {

    private static final String BASE_URL =
        "https://www.thesportsdb.com/api/v1/json/123";

    private MockRestServiceServer server;
    private SportsDbClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
            .baseUrl(BASE_URL);

        server = MockRestServiceServer.bindTo(builder).build();

        client = new SportsDbClient(builder.build());
    }

    @Test
    @DisplayName("시즌 경기 응답을 콘텐츠 DTO로 변환한다")
    void fetchSeasonEvents() {
        server.expect(requestTo(
            BASE_URL + "/eventsseason.php?id=4328&s=2025-2026"
        )).andRespond(withSuccess("""
            {
              "events": [
                {
                  "idEvent": "12345",
                  "strEvent": "Team A vs Team B",
                  "strDescriptionEN": null,
                  "strSport": "Soccer",
                  "strLeague": "English Premier League",
                  "strPoster": "https://example.com/poster.jpg",
                  "strThumb": "https://example.com/thumb.jpg"
                }
              ]
            }
            """, MediaType.APPLICATION_JSON));

        List<ExternalContentCandidate> results =
            client.fetchSeasonEvents(4328, "2025-2026");

        assertThat(results).hasSize(1);

        ExternalContentCandidate content = results.get(0);

        assertThat(content.source())
            .isEqualTo(ContentSource.THE_SPORTS_DB);
        assertThat(content.type()).isEqualTo(ContentType.SPORT);
        assertThat(content.externalId()).isEqualTo("12345");
        assertThat(content.title()).isEqualTo("Team A vs Team B");
        assertThat(content.description()).isEmpty();
        assertThat(content.thumbnailUrl())
            .isEqualTo("https://example.com/poster.jpg");
        assertThat(content.tags())
            .containsExactlyInAnyOrder(
                "Soccer", "English Premier League"
            );

        server.verify();
    }

    @Test
    @DisplayName("포스터가 없으면 썸네일을 사용한다")
    void fetchDayEvents() {
        server.expect(requestTo(
            BASE_URL + "/eventsday.php?d=2026-12-22&l=4328"
        )).andRespond(withSuccess("""
            {
              "events": [
                {
                  "idEvent": "12346",
                  "strEvent": "Team C vs Team D",
                  "strPoster": "",
                  "strThumb": "https://example.com/thumb.jpg"
                }
              ]
            }
            """, MediaType.APPLICATION_JSON));

        List<ExternalContentCandidate> results =
            client.fetchDayEvents(
                LocalDate.of(2026, 12, 22), 4328
            );

        assertThat(results).hasSize(1);
        assertThat(results.get(0).thumbnailUrl())
            .isEqualTo("https://example.com/thumb.jpg");
        assertThat(results.get(0).tags()).isEmpty();

        server.verify();
    }

    @Test
    @DisplayName("경기가 없으면 빈 목록을 반환한다")
    void fetchEmptyEvents() {
        server.expect(requestTo(
            BASE_URL + "/eventsseason.php?id=4328&s=2025-2026"
        )).andRespond(withSuccess("""
            {"events": null}
            """, MediaType.APPLICATION_JSON));

        assertThat(client.fetchSeasonEvents(4328, "2025-2026"))
            .isEmpty();

        server.verify();
    }

    @Test
    @DisplayName("외부 API 요청 제한 오류를 전달한다")
    void rejectRateLimit() {
        server.expect(requestTo(
            BASE_URL + "/eventsseason.php?id=4328&s=2025-2026"
        )).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThatThrownBy(() ->
            client.fetchSeasonEvents(4328, "2025-2026")
        ).isInstanceOf(RestClientResponseException.class);

        server.verify();
    }

    @Test
    @DisplayName("잘못된 조회 조건은 거부한다")
    void rejectInvalidParameters() {
        assertThatThrownBy(() ->
            client.fetchSeasonEvents(0, "2025-2026")
        ).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() ->
            client.fetchDayEvents(null, 4328)
        ).isInstanceOf(IllegalArgumentException.class);
    }
}
