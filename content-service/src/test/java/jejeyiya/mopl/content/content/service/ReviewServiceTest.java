package jejeyiya.mopl.content.content.service;

import jejeyiya.mopl.content.content.dto.request.ReviewCreateRequest;
import jejeyiya.mopl.content.content.dto.request.ReviewUpdateRequest;
import jejeyiya.mopl.content.content.dto.response.UserSummary;
import jejeyiya.mopl.content.content.entity.Content;
import jejeyiya.mopl.content.content.entity.Review;
import jejeyiya.mopl.content.content.mapper.ReviewMapper;
import jejeyiya.mopl.content.content.repository.ContentRepository;
import jejeyiya.mopl.content.content.repository.ReviewRepository;
import jejeyiya.mopl.content.global.exception.ErrorCode;
import jejeyiya.mopl.content.global.exception.MoplException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ContentRepository contentRepository;

    @Mock
    private ReviewMapper reviewMapper;

    @InjectMocks
    private ReviewService reviewService;

    private final UUID contentId = UUID.randomUUID();
    private final UUID reviewId = UUID.randomUUID();
    private final UserSummary author =
        new UserSummary(UUID.randomUUID(), "작성자", null);

    @Test
    @DisplayName("리뷰 등록 시 평점 합계와 리뷰 개수를 증가시킨다")
    void createReview() {
        Content content = mock(Content.class);
        when(content.getId()).thenReturn(contentId);

        when(contentRepository.findForUpdateByIdAndDeletedAtIsNull(contentId))
            .thenReturn(Optional.of(content));

        when(reviewRepository.save(any(Review.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        when(contentRepository.adjustRatingStatistics(
            eq(contentId), eq(BigDecimal.valueOf(4)), eq(1L), any(Instant.class)
        )).thenReturn(1);

        reviewService.create(
            new ReviewCreateRequest(contentId, "좋아요", BigDecimal.valueOf(4)),
            author
        );

        verify(reviewRepository).save(any(Review.class));
        verify(contentRepository).adjustRatingStatistics(
            eq(contentId), eq(BigDecimal.valueOf(4)), eq(1L), any(Instant.class)
        );
    }

    @Test
    @DisplayName("같은 콘텐츠에 중복 리뷰를 작성할 수 없다")
    void rejectDuplicateReview() {
        Content content = mock(Content.class);
        when(content.getId()).thenReturn(contentId);

        when(contentRepository.findForUpdateByIdAndDeletedAtIsNull(contentId))
            .thenReturn(Optional.of(content));

        when(reviewRepository.existsByContentIdAndAuthorId(contentId, author.userId()))
            .thenReturn(true);

        assertThatThrownBy(() -> reviewService.create(
            new ReviewCreateRequest(contentId, "중복 리뷰", BigDecimal.valueOf(4)),
            author
        )).isInstanceOfSatisfying(MoplException.class, ex ->
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_REVIEW));

        verify(reviewRepository, never()).save(any(Review.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "6", "3.5"})
    @DisplayName("1~5 정수가 아닌 평점을 거부한다")
    void rejectInvalidRating(String value) {
        assertThatThrownBy(() -> reviewService.create(
            new ReviewCreateRequest(contentId, "리뷰", new BigDecimal(value)),
            author
        )).isInstanceOfSatisfying(MoplException.class, ex ->
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT_VALUE));

        verifyNoInteractions(reviewRepository, contentRepository);
    }

    @Test
    @DisplayName("리뷰 수정 시 변경된 평점의 차이만 반영한다")
    void updateReview() {
        Review review = prepareReview(author.userId());
        when(review.getContent().getId()).thenReturn(contentId);

        when(contentRepository.adjustRatingStatistics(
            eq(contentId), eq(BigDecimal.ONE), eq(0L), any(Instant.class)
        )).thenReturn(1);

        reviewService.update(
            reviewId,
            new ReviewUpdateRequest("수정된 리뷰", BigDecimal.valueOf(5)),
            author
        );

        assertThat(review.getText()).isEqualTo("수정된 리뷰");
        assertThat(review.getRating()).isEqualByComparingTo("5");

        verify(contentRepository).adjustRatingStatistics(
            eq(contentId), eq(BigDecimal.ONE), eq(0L), any(Instant.class)
        );
    }

    @Test
    @DisplayName("리뷰 내용만 수정하면 평점 집계를 변경하지 않는다")
    void updateTextOnly() {
        Review review = prepareReview(author.userId());

        reviewService.update(
            reviewId,
            new ReviewUpdateRequest("수정된 리뷰", null),
            author
        );

        assertThat(review.getText()).isEqualTo("수정된 리뷰");
        assertThat(review.getRating()).isEqualByComparingTo("4");

        verify(contentRepository, never()).adjustRatingStatistics(
            any(), any(), anyLong(), any()
        );
    }

    @Test
    @DisplayName("리뷰 삭제 시 평점 합계와 리뷰 개수를 감소시킨다")
    void deleteReview() {
        Review review = prepareReview(author.userId());
        when(review.getContent().getId()).thenReturn(contentId);

        when(contentRepository.adjustRatingStatistics(
            eq(contentId), eq(BigDecimal.valueOf(-4)), eq(-1L), any(Instant.class)
        )).thenReturn(1);

        reviewService.delete(reviewId, author.userId());

        verify(reviewRepository).delete(review);
        verify(contentRepository).adjustRatingStatistics(
            eq(contentId), eq(BigDecimal.valueOf(-4)), eq(-1L), any(Instant.class)
        );
    }

    @Test
    @DisplayName("다른 사용자의 리뷰를 수정할 수 없다")
    void rejectUnauthorizedUpdate() {
        prepareReview(UUID.randomUUID());

        assertThatThrownBy(() -> reviewService.update(
            reviewId,
            new ReviewUpdateRequest("수정 시도", BigDecimal.valueOf(5)),
            author
        )).isInstanceOfSatisfying(MoplException.class, ex ->
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.REVIEW_ACCESS_DENIED));

        verifyNoInteractions(reviewMapper);
    }

    private Review prepareReview(UUID authorId) {
        Content content = mock(Content.class);

        Review review = Review.create(
            content, authorId, "기존 리뷰", BigDecimal.valueOf(4)
        );

        when(reviewRepository.findContentIdById(reviewId))
            .thenReturn(Optional.of(contentId));

        when(contentRepository.findForUpdateByIdAndDeletedAtIsNull(contentId))
            .thenReturn(Optional.of(content));

        when(reviewRepository.findForUpdateByIdAndContentId(reviewId, contentId))
            .thenReturn(Optional.of(review));

        return review;
    }
}
