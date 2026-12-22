package jejeyiya.mopl.content.content.repository;

import jakarta.persistence.EntityManager;
import jejeyiya.mopl.content.content.dto.SortDirection;
import jejeyiya.mopl.content.content.dto.request.ReviewSearchRequest;
import jejeyiya.mopl.content.content.entity.Content;
import jejeyiya.mopl.content.content.entity.ContentType;
import jejeyiya.mopl.content.content.entity.Review;
import jejeyiya.mopl.content.global.exception.MoplException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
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
class ReviewQueryRepositoryTest {

    @Autowired
    private ReviewQueryRepository reviewQueryRepository;

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private EntityManager entityManager;

    @ParameterizedTest
    @EnumSource(SortDirection.class)
    @DisplayName("평점이 같아도 커서 조회 시 중복과 누락이 없다")
    void searchByRating(SortDirection direction) {
        Content content = createContent();

        Review first = createReview(content, 5);
        Review second = createReview(content, 5);
        Review third = createReview(content, 4);

        createReview(createContent(), 3);

        entityManager.flush();
        entityManager.clear();

        CursorSlice<Review> page1 = reviewQueryRepository.search(
            new ReviewSearchRequest(
                content.getId(), null, null, 2, direction, "rating"
            )
        );

        assertThat(page1.data()).hasSize(2);
        assertThat(page1.hasNext()).isTrue();
        assertThat(page1.totalCount()).isEqualTo(3);

        CursorSlice<Review> page2 = reviewQueryRepository.search(
            new ReviewSearchRequest(
                content.getId(),
                page1.nextCursor(),
                page1.nextIdAfter(),
                2, direction, "rating"
            )
        );

        assertThat(page2.data()).hasSize(1);
        assertThat(page2.hasNext()).isFalse();
        assertThat(page2.totalCount()).isEqualTo(3);
        assertThat(page2.nextCursor()).isNull();
        assertThat(page2.nextIdAfter()).isNull();

        var reviews = new java.util.ArrayList<>(page1.data());
        reviews.addAll(page2.data());

        assertThat(reviews)
            .extracting(Review::getId)
            .containsExactlyInAnyOrder(
                first.getId(), second.getId(), third.getId()
            );

        assertThat(reviews)
            .extracting(Review::getRating)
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
        Content content = createContent();

        Review first = createReview(content, 4);
        Review second = createReview(content, 5);

        entityManager.flush();
        entityManager.clear();

        CursorSlice<Review> page1 = reviewQueryRepository.search(
            new ReviewSearchRequest(
                content.getId(), null, null, 1,
                direction, "createdAt"
            )
        );

        CursorSlice<Review> page2 = reviewQueryRepository.search(
            new ReviewSearchRequest(
                content.getId(),
                page1.nextCursor(),
                page1.nextIdAfter(),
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
    @DisplayName("삭제된 콘텐츠의 리뷰는 조회하지 않는다")
    void excludeDeletedContent() {
        Content content = createContent();
        createReview(content, 5);

        content.softDelete(Instant.now());

        entityManager.flush();
        entityManager.clear();

        CursorSlice<Review> result = reviewQueryRepository.search(
            new ReviewSearchRequest(
                content.getId(), null, null, 20,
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
        for (String sortBy : Set.of("rating", "createdAt")) {
            assertThatThrownBy(() -> reviewQueryRepository.search(
                new ReviewSearchRequest(
                    UUID.randomUUID(), "invalid",
                    UUID.randomUUID(), 20,
                    SortDirection.DESCENDING, sortBy
                )
            )).isInstanceOf(MoplException.class);
        }
    }

    @Test
    @DisplayName("커서와 ID 중 하나만 전달하면 거부한다")
    void rejectIncompleteCursor() {
        assertThatThrownBy(() -> reviewQueryRepository.search(
            new ReviewSearchRequest(
                UUID.randomUUID(), "5", null, 20,
                SortDirection.DESCENDING, "rating"
            )
        )).isInstanceOf(MoplException.class);
    }

    @Test
    @DisplayName("조회 개수가 0이면 거부한다")
    void rejectInvalidLimit() {
        assertThatThrownBy(() -> reviewQueryRepository.search(
            new ReviewSearchRequest(
                UUID.randomUUID(), null, null, 0,
                SortDirection.DESCENDING, "rating"
            )
        )).isInstanceOf(MoplException.class);
    }

    private Content createContent() {
        return contentRepository.save(
            Content.create(
                ContentType.MOVIE,
                "테스트 콘텐츠",
                "테스트 설명",
                "https://example.com/image.jpg",
                Set.of(),
                null,
                null
            )
        );
    }

    private Review createReview(Content content, int rating) {
        return reviewRepository.save(
            Review.create(
                content,
                UUID.randomUUID(),
                "테스트 리뷰",
                BigDecimal.valueOf(rating)
            )
        );
    }
}
