package jejeyiya.mopl.content.content.external.tmdb;

import jejeyiya.mopl.content.content.dto.ExternalContentCandidate;
import jejeyiya.mopl.content.content.entity.ContentSource;
import jejeyiya.mopl.content.content.entity.ContentType;
import java.util.Map;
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

class TmdbClientTest {

    private MockRestServiceServer server;
    private TmdbClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
            .baseUrl("https://api.themoviedb.org/3");

        server = MockRestServiceServer.bindTo(builder).build();

        client = new TmdbClient(
            builder.build(),
            "https://image.tmdb.org/t/p/w500",
            "ko-KR"
        );
    }

    @Test
    @DisplayName("영화 응답을 외부 콘텐츠 DTO로 변환한다")
    void fetchMovies() {
        server.expect(requestTo(
            "https://api.themoviedb.org/3/movie/popular?language=ko-KR&page=1"
        )).andRespond(withSuccess("""
            {
              "results": [
                {
                  "id": 123,
                  "title": "테스트 영화",
                  "overview": null,
                  "poster_path": "/poster.jpg",
                  "genre_ids": [28, 999]
                }
              ],
              "total_pages": 5
            }
            """, MediaType.APPLICATION_JSON));

        TmdbClient.Page result = client.fetchPopular(
            ContentType.MOVIE, 1, Map.of(28, "액션")
        );

        ExternalContentCandidate content = result.contents().get(0);

        assertThat(content.source()).isEqualTo(ContentSource.TMDB);
        assertThat(content.type()).isEqualTo(ContentType.MOVIE);
        assertThat(content.externalId()).isEqualTo("123");
        assertThat(content.title()).isEqualTo("테스트 영화");
        assertThat(content.description()).isEmpty();
        assertThat(content.thumbnailUrl())
            .isEqualTo("https://image.tmdb.org/t/p/w500/poster.jpg");
        assertThat(content.tags()).containsExactly("액션");
        assertThat(result.totalPages()).isEqualTo(5);

        server.verify();
    }

    @Test
    @DisplayName("TV 시리즈의 원제와 누락된 썸네일을 처리한다")
    void fetchTvSeries() {
        server.expect(requestTo(
            "https://api.themoviedb.org/3/tv/popular?language=ko-KR&page=1"
        )).andRespond(withSuccess("""
            {
              "results": [
                {
                  "id": 456,
                  "name": "",
                  "original_name": "Original Series",
                  "overview": "설명",
                  "poster_path": null
                }
              ],
              "total_pages": 1
            }
            """, MediaType.APPLICATION_JSON));

        TmdbClient.Page result = client.fetchPopular(
            ContentType.TV_SERIES, 1, Map.of()
        );

        ExternalContentCandidate content = result.contents().get(0);

        assertThat(content.type()).isEqualTo(ContentType.TV_SERIES);
        assertThat(content.title()).isEqualTo("Original Series");
        assertThat(content.thumbnailUrl()).isNull();
        assertThat(content.tags()).isEmpty();

        server.verify();
    }

    @Test
    @DisplayName("장르 ID를 장르 이름으로 변환한다")
    void fetchGenres() {
        server.expect(requestTo(
            "https://api.themoviedb.org/3/genre/movie/list?language=ko-KR"
        )).andRespond(withSuccess("""
            {
              "genres": [
                {"id": 28, "name": "액션"},
                {"id": 35, "name": "코미디"}
              ]
            }
            """, MediaType.APPLICATION_JSON));

        assertThat(client.fetchGenres(ContentType.MOVIE))
            .containsEntry(28, "액션")
            .containsEntry(35, "코미디");

        server.verify();
    }

    @Test
    @DisplayName("외부 API 인증 실패를 정상 처리로 간주하지 않는다")
    void rejectUnauthorized() {
        server.expect(requestTo(
            "https://api.themoviedb.org/3/movie/popular?language=ko-KR&page=1"
        )).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() ->
            client.fetchPopular(ContentType.MOVIE, 1, Map.of())
        ).isInstanceOf(RestClientResponseException.class);

        server.verify();
    }

    @Test
    @DisplayName("지원하지 않는 콘텐츠 타입은 거부한다")
    void rejectUnsupportedType() {
        assertThatThrownBy(() ->
            client.fetchGenres(ContentType.SPORT)
        ).isInstanceOf(IllegalArgumentException.class);
    }
}
