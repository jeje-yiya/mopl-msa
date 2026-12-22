package jejeyiya.mopl.content.content.service;

import jejeyiya.mopl.content.content.dto.request.ReviewCreateRequest;
import jejeyiya.mopl.content.content.dto.request.ReviewUpdateRequest;
import jejeyiya.mopl.content.content.dto.response.ReviewDto;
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
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ContentRepository contentRepository;
    private final ReviewMapper reviewMapper;

    @Transactional
    public ReviewDto create(
        ReviewCreateRequest request,
        UserSummary author
    ) {
        validateRating(request.rating());

        Content content = lockContent(request.contentId());

        if (reviewRepository.existsByContentIdAndAuthorId(
            content.getId(), author.userId()
        )) {
            throw new MoplException(ErrorCode.DUPLICATE_REVIEW);
        }

        Review review = Review.create(
            content,
            author.userId(),
            request.text(),
            request.rating()
        );

        Review savedReview = reviewRepository.save(review);
        ReviewDto response = reviewMapper.toDto(savedReview, author);

        adjustStatistics(content.getId(), request.rating(), 1L);

        return response;
    }

    @Transactional
    public ReviewDto update(
        UUID reviewId,
        ReviewUpdateRequest request,
        UserSummary author
    ) {
        Review review = findForUpdate(reviewId, author.userId());

        BigDecimal oldRating = review.getRating();

        BigDecimal newRating = request.rating() != null
            ? request.rating()
            : oldRating;

        validateRating(newRating);

        String text = request.text() != null
            ? request.text()
            : review.getText();

        review.update(text, newRating);

        ReviewDto response = reviewMapper.toDto(review, author);
        BigDecimal delta = newRating.subtract(oldRating);

        if (delta.signum() != 0) {
            adjustStatistics(review.getContent().getId(), delta, 0L);
        }

        return response;
    }

    @Transactional
    public void delete(UUID reviewId, UUID requesterId) {
        Review review = findForUpdate(reviewId, requesterId);

        UUID contentId = review.getContent().getId();
        BigDecimal rating = review.getRating();

        reviewRepository.delete(review);

        adjustStatistics(contentId, rating.negate(), -1L);
    }

    private Content lockContent(UUID contentId) {
        return contentRepository
            .findForUpdateByIdAndDeletedAtIsNull(contentId)
            .orElseThrow(() -> new MoplException(ErrorCode.CONTENT_NOT_FOUND));
    }

    private Review findForUpdate(UUID reviewId, UUID requesterId) {
        UUID contentId = reviewRepository.findContentIdById(reviewId)
            .orElseThrow(() -> new MoplException(ErrorCode.REVIEW_NOT_FOUND));

        lockContent(contentId);

        Review review = reviewRepository
            .findForUpdateByIdAndContentId(reviewId, contentId)
            .orElseThrow(() -> new MoplException(ErrorCode.REVIEW_NOT_FOUND));

        if (!review.getAuthorId().equals(requesterId)) {
            throw new MoplException(ErrorCode.REVIEW_ACCESS_DENIED);
        }

        return review;
    }

    private void adjustStatistics(
        UUID contentId,
        BigDecimal ratingDelta,
        long countDelta
    ) {
        int updated = contentRepository.adjustRatingStatistics(
            contentId,
            ratingDelta,
            countDelta,
            Instant.now()
        );

        if (updated != 1) {
            throw new MoplException(ErrorCode.CONTENT_NOT_FOUND);
        }
    }

    private void validateRating(BigDecimal rating) {
        if (rating == null
            || rating.compareTo(BigDecimal.ONE) < 0
            || rating.compareTo(BigDecimal.valueOf(5)) > 0
            || rating.stripTrailingZeros().scale() > 0) {
            throw new MoplException(ErrorCode.INVALID_INPUT_VALUE);
        }
    }
}