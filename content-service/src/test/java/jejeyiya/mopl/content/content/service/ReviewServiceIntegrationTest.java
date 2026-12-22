package jejeyiya.mopl.content.content.service;

import jejeyiya.mopl.content.content.dto.request.ReviewCreateRequest;
import jejeyiya.mopl.content.content.dto.request.ReviewUpdateRequest;
import jejeyiya.mopl.content.content.dto.response.ReviewDto;
import jejeyiya.mopl.content.content.dto.response.UserSummary;
import jejeyiya.mopl.content.content.entity.Content;
import jejeyiya.mopl.content.content.entity.ContentType;
import jejeyiya.mopl.content.content.repository.ContentRepository;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ReviewServiceIntegrationTest {

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private ReviewService reviewService;

    @Test
    @DisplayName("리뷰 등록·수정·삭제 시 DB 평점 집계가 일치한다")
    void verifyRatingStatistics() {
        Content content = contentRepository.saveAndFlush(
            Content.create(
                ContentType.MOVIE,
                "평점 집계 테스트",
                "테스트 설명",
                "https://example.com/image.jpg",
                Set.of(),
                null,
                null
            )
        );

        UUID contentId = content.getId();
        UserSummary first = new UserSummary(UUID.randomUUID(), "첫 번째 사용자", null);
        UserSummary second = new UserSummary(UUID.randomUUID(), "두 번째 사용자", null);

        ReviewDto firstReview = reviewService.create(
            new ReviewCreateRequest(contentId, "좋아요", BigDecimal.valueOf(4)),
            first
        );

        assertStatistics(contentId, "4", 1L, "4");

        ReviewDto secondReview = reviewService.create(
            new ReviewCreateRequest(contentId, "최고예요", BigDecimal.valueOf(5)),
            second
        );

        assertStatistics(contentId, "9", 2L, "4.5");

        reviewService.update(
            firstReview.id(),
            new ReviewUpdateRequest(null, BigDecimal.valueOf(3)),
            first
        );

        assertStatistics(contentId, "8", 2L, "4");

        reviewService.delete(secondReview.id(), second.userId());

        assertStatistics(contentId, "3", 1L, "3");

        reviewService.delete(firstReview.id(), first.userId());

        assertStatistics(contentId, "0", 0L, "0");

        contentRepository.deleteById(contentId);
    }

    private void assertStatistics(
        UUID contentId,
        String ratingSum,
        long reviewCount,
        String averageRating
    ) {
        Content content = contentRepository.findById(contentId).orElseThrow();

        assertThat(content.getRatingSum()).isEqualByComparingTo(ratingSum);
        assertThat(content.getReviewCount()).isEqualTo(reviewCount);
        assertThat(content.getAverageRating()).isEqualByComparingTo(averageRating);
    }
}
