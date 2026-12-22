package jejeyiya.mopl.content.content.repository;

import jakarta.persistence.EntityManager;
import jejeyiya.mopl.content.content.dto.SortDirection;
import jejeyiya.mopl.content.content.dto.request.ContentSearchRequest;
import jejeyiya.mopl.content.content.entity.Content;
import jejeyiya.mopl.content.content.entity.ContentType;
import jejeyiya.mopl.content.global.exception.MoplException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ContentQueryRepositoryTest {

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private ContentQueryRepository contentQueryRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("타입, 키워드, 태그를 조합하여 검색한다")
    void searchWithFilters() {
        Content first = createContent(
            ContentType.MOVIE, "우주 영화", "설명",
            Set.of("액션", "SF")
        );

        Content second = createContent(
            ContentType.MOVIE, "다른 영화", "우주 이야기",
            Set.of("드라마")
        );

        createContent(
            ContentType.TV_SERIES, "우주 드라마", "설명",
            Set.of("액션")
        );

        createContent(
            ContentType.MOVIE, "우주 영화", "설명",
            Set.of("코미디")
        );

        createContent(
            ContentType.MOVIE, "바다 영화", "설명",
            Set.of("액션")
        );

        Content deleted = createContent(
            ContentType.MOVIE, "우주 영화", "설명",
            Set.of("액션")
        );

        deleted.softDelete(Instant.now());

        entityManager.flush();
        entityManager.clear();

        CursorSlice<Content> result = contentQueryRepository.search(
            new ContentSearchRequest(
                "movie", "우주", List.of("액션", "드라마", "SF"),
                null, null, 20,
                SortDirection.DESCENDING, "createdAt"
            )
        );

        assertThat(result.data())
            .extracting(Content::getId)
            .containsExactlyInAnyOrder(
                first.getId(), second.getId()
            );

        assertThat(result.totalCount()).isEqualTo(2);
        assertThat(result.hasNext()).isFalse();

        assertThat(result.data()).allMatch(
            item -> Hibernate.isInitialized(item.getTags())
        );
    }

    @ParameterizedTest
    @EnumSource(SortDirection.class)
    @DisplayName("평점이 동일한 콘텐츠도 중복 없이 페이지를 조회한다")
    void searchByRating(SortDirection direction) {
        String keyword = UUID.randomUUID().toString();

        Content first = createContent(
            ContentType.MOVIE, keyword, "설명", Set.of()
        );

        Content second = createContent(
            ContentType.MOVIE, keyword, "설명", Set.of()
        );

        Content third = createContent(
            ContentType.MOVIE, keyword, "설명", Set.of()
        );

        setRating(first, 5);
        setRating(second, 5);
        setRating(third, 4);

        CursorSlice<Content> page1 = contentQueryRepository.search(
            new ContentSearchRequest(
                null, keyword, null, null, null, 2,
                direction, "rate"
            )
        );

        assertThat(page1.hasNext()).isTrue();
        assertThat(page1.data()).hasSize(2);

        CursorSlice<Content> page2 = contentQueryRepository.search(
            new ContentSearchRequest(
                null, keyword, null,
                page1.nextCursor(), page1.nextIdAfter(),
                2, direction, "rate"
            )
        );

        assertThat(page2.hasNext()).isFalse();
        assertThat(page2.data()).hasSize(1);
        assertThat(page2.totalCount()).isEqualTo(3);

        List<Content> contents = new ArrayList<>(page1.data());
        contents.addAll(page2.data());

        assertThat(contents)
            .extracting(Content::getId)
            .containsExactlyInAnyOrder(
                first.getId(), second.getId(), third.getId()
            );

        assertThat(contents)
            .extracting(Content::getAverageRating)
            .isSortedAccordingTo(
                direction == SortDirection.ASCENDING
                    ? BigDecimal::compareTo
                    : (a, b) -> b.compareTo(a)
            );
    }

    @ParameterizedTest
    @EnumSource(SortDirection.class)
    @DisplayName("생성일 기준으로 다음 페이지를 조회한다")
    void searchByCreatedAt(SortDirection direction) {
        String keyword = UUID.randomUUID().toString();

        Content first = createContent(
            ContentType.MOVIE, keyword, "설명", Set.of()
        );

        Content second = createContent(
            ContentType.MOVIE, keyword, "설명", Set.of()
        );

        entityManager.flush();
        entityManager.clear();

        CursorSlice<Content> page1 = contentQueryRepository.search(
            new ContentSearchRequest(
                null, keyword, null, null, null, 1,
                direction, "createdAt"
            )
        );

        CursorSlice<Content> page2 = contentQueryRepository.search(
            new ContentSearchRequest(
                null, keyword, null,
                page1.nextCursor(), page1.nextIdAfter(),
                1, direction, "createdAt"
            )
        );

        assertThat(page1.hasNext()).isTrue();
        assertThat(page2.hasNext()).isFalse();

        assertThat(Set.of(
            page1.data().get(0).getId(),
            page2.data().get(0).getId()
        )).containsExactlyInAnyOrder(
            first.getId(), second.getId()
        );
    }

    @Test
    @DisplayName("검색 결과가 없으면 빈 페이지를 반환한다")
    void searchEmptyResult() {
        CursorSlice<Content> result = contentQueryRepository.search(
            new ContentSearchRequest(
                null, UUID.randomUUID().toString(), null,
                null, null, 20,
                SortDirection.DESCENDING, "createdAt"
            )
        );

        assertThat(result.data()).isEmpty();
        assertThat(result.totalCount()).isZero();
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    @DisplayName("잘못된 커서 값은 거부한다")
    void rejectInvalidCursor() {
        for (String sortBy : List.of("rate", "createdAt")) {
            assertThatThrownBy(() -> contentQueryRepository.search(
                new ContentSearchRequest(
                    null, null, null, "invalid", UUID.randomUUID(),
                    20, SortDirection.DESCENDING, sortBy
                )
            )).isInstanceOf(MoplException.class);
        }
    }

    @Test
    @DisplayName("허용 범위를 벗어난 조회 개수는 거부한다")
    void rejectInvalidLimit() {
        for (int limit : List.of(0, 101)) {
            assertThatThrownBy(() -> contentQueryRepository.search(
                new ContentSearchRequest(
                    null, null, null, null, null, limit,
                    SortDirection.DESCENDING, "createdAt"
                )
            )).isInstanceOf(MoplException.class);
        }
    }

    private Content createContent(
        ContentType type,
        String title,
        String description,
        Set<String> tags
    ) {
        return contentRepository.saveAndFlush(
            Content.create(
                type, title, description,
                "https://example.com/image.jpg",
                tags, null, null
            )
        );
    }

    private void setRating(Content content, int rating) {
        contentRepository.adjustRatingStatistics(
            content.getId(),
            BigDecimal.valueOf(rating),
            1L,
            Instant.now()
        );
    }
}
