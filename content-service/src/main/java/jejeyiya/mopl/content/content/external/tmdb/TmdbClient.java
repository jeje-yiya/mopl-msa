package jejeyiya.mopl.content.content.external.tmdb;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jejeyiya.mopl.content.content.dto.ExternalContentCandidate;
import jejeyiya.mopl.content.content.entity.ContentSource;
import jejeyiya.mopl.content.content.entity.ContentType;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Component
public class TmdbClient {

    private final RestClient restClient;
    private final String imageBaseUrl;
    private final String language;

    public TmdbClient(
        @Qualifier("tmdbRestClient") RestClient restClient,
        @Value("${mopl.external.tmdb.image-base-url}") String imageBaseUrl,
        @Value("${mopl.external.tmdb.language}") String language
    ) {
        this.restClient = restClient;
        this.imageBaseUrl = imageBaseUrl;
        this.language = language;
    }

    public Map<Integer, String> fetchGenres(ContentType type) {
        GenreResponse response = restClient.get()
            .uri(builder -> builder
                .path("/genre/" + mediaPath(type) + "/list")
                .queryParam("language", language)
                .build())
            .retrieve()
            .body(GenreResponse.class);

        if (response == null || response.genres() == null) {
            throw new IllegalStateException("TMDB 장르 응답이 비어 있습니다.");
        }

        Map<Integer, String> genres = new HashMap<>();

        for (Genre genre : response.genres()) {
            genres.put(genre.id(), genre.name());
        }

        return genres;
    }

    public Page fetchPopular(
        ContentType type,
        int page,
        Map<Integer, String> genres
    ) {
        if (page < 1) {
            throw new IllegalArgumentException("페이지는 1 이상이어야 합니다.");
        }

        PopularResponse response = restClient.get()
            .uri(builder -> builder
                .path("/" + mediaPath(type) + "/popular")
                .queryParam("language", language)
                .queryParam("page", page)
                .build())
            .retrieve()
            .body(PopularResponse.class);

        if (response == null || response.results() == null) {
            throw new IllegalStateException("TMDB 목록 응답이 비어 있습니다.");
        }

        List<ExternalContentCandidate> contents = response.results().stream()
            .filter(item -> item.id() != null && item.id() > 0)
            .map(item -> toCandidate(type, item, genres))
            .filter(item -> StringUtils.hasText(item.title()))
            .toList();

        return new Page(contents, response.totalPages());
    }

    private ExternalContentCandidate toCandidate(
        ContentType type,
        Item item,
        Map<Integer, String> genres
    ) {
        String title = type == ContentType.MOVIE
            ? item.title()
            : item.name();

        if (!StringUtils.hasText(title)) {
            title = type == ContentType.MOVIE
                ? item.originalTitle()
                : item.originalName();
        }

        String thumbnailUrl = StringUtils.hasText(item.posterPath())
            ? imageBaseUrl + item.posterPath()
            : null;

        Set<String> tags = new HashSet<>();

        if (item.genreIds() != null) {
            for (Integer genreId : item.genreIds()) {
                String genre = genres.get(genreId);

                if (StringUtils.hasText(genre)) {
                    tags.add(genre);
                }
            }
        }

        return new ExternalContentCandidate(
            ContentSource.TMDB,
            type,
            item.id().toString(),
            title,
            item.overview(),
            thumbnailUrl,
            tags
        );
    }

    private String mediaPath(ContentType type) {
        return switch (type) {
            case MOVIE -> "movie";
            case TV_SERIES -> "tv";
            default -> throw new IllegalArgumentException(
                "TMDB에서 지원하지 않는 콘텐츠 타입입니다."
            );
        };
    }

    public record Page(
        List<ExternalContentCandidate> contents,
        int totalPages
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PopularResponse(
        List<Item> results,
        @JsonProperty("total_pages") int totalPages
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Item(
        Long id,
        String title,
        String name,
        @JsonProperty("original_title") String originalTitle,
        @JsonProperty("original_name") String originalName,
        String overview,
        @JsonProperty("poster_path") String posterPath,
        @JsonProperty("genre_ids") List<Integer> genreIds
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GenreResponse(List<Genre> genres) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Genre(Integer id, String name) {
    }
}
