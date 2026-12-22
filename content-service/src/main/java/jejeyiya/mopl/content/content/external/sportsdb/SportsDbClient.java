package jejeyiya.mopl.content.content.external.sportsdb;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jejeyiya.mopl.content.content.dto.ExternalContentCandidate;
import jejeyiya.mopl.content.content.entity.ContentSource;
import jejeyiya.mopl.content.content.entity.ContentType;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Component
public class SportsDbClient {

    private final RestClient restClient;

    public SportsDbClient(
        @Qualifier("sportsDbRestClient") RestClient restClient
    ) {
        this.restClient = restClient;
    }

    public List<ExternalContentCandidate> fetchSeasonEvents(
        long leagueId,
        String season
    ) {
        if (leagueId < 1 || !StringUtils.hasText(season)) {
            throw new IllegalArgumentException(
                "리그 ID와 시즌 정보가 필요합니다."
            );
        }

        EventResponse response = restClient.get()
            .uri(builder -> builder
                .path("/eventsseason.php")
                .queryParam("id", leagueId)
                .queryParam("s", season)
                .build())
            .retrieve()
            .body(EventResponse.class);

        return toCandidates(response);
    }

    public List<ExternalContentCandidate> fetchDayEvents(
        LocalDate date,
        long leagueId
    ) {
        if (date == null || leagueId < 1) {
            throw new IllegalArgumentException(
                "날짜와 리그 ID가 필요합니다."
            );
        }

        EventResponse response = restClient.get()
            .uri(builder -> builder
                .path("/eventsday.php")
                .queryParam("d", date)
                .queryParam("l", leagueId)
                .build())
            .retrieve()
            .body(EventResponse.class);

        return toCandidates(response);
    }

    private List<ExternalContentCandidate> toCandidates(
        EventResponse response
    ) {
        if (response == null) {
            throw new IllegalStateException(
                "TheSportsDB 응답이 비어 있습니다."
            );
        }

        if (response.events() == null) {
            return List.of();
        }

        return response.events().stream()
            .filter(event -> StringUtils.hasText(event.id()))
            .filter(event -> StringUtils.hasText(event.title()))
            .map(this::toCandidate)
            .toList();
    }

    private ExternalContentCandidate toCandidate(Event event) {
        String thumbnailUrl = StringUtils.hasText(event.poster())
            ? event.poster()
            : event.thumbnail();

        Set<String> tags = new HashSet<>();

        if (StringUtils.hasText(event.sport())) {
            tags.add(event.sport());
        }

        if (StringUtils.hasText(event.league())) {
            tags.add(event.league());
        }

        return new ExternalContentCandidate(
            ContentSource.THE_SPORTS_DB,
            ContentType.SPORT,
            event.id(),
            event.title(),
            event.description(),
            thumbnailUrl,
            tags
        );
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record EventResponse(List<Event> events) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Event(
        @JsonProperty("idEvent") String id,
        @JsonProperty("strEvent") String title,
        @JsonProperty("strDescriptionEN") String description,
        @JsonProperty("strSport") String sport,
        @JsonProperty("strLeague") String league,
        @JsonProperty("strPoster") String poster,
        @JsonProperty("strThumb") String thumbnail
    ) {
    }
}
