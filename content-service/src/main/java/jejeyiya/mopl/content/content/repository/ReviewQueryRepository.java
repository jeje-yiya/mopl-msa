package jejeyiya.mopl.content.content.repository;

import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jejeyiya.mopl.content.content.dto.SortDirection;
import jejeyiya.mopl.content.content.dto.request.ReviewSearchRequest;
import jejeyiya.mopl.content.content.entity.QReview;
import jejeyiya.mopl.content.content.entity.Review;
import jejeyiya.mopl.content.global.exception.ErrorCode;
import jejeyiya.mopl.content.global.exception.MoplException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewQueryRepository {

    private final JPAQueryFactory queryFactory;
    private final QReview review = QReview.review;

    public CursorSlice<Review> search(ReviewSearchRequest request) {
        validate(request);

        boolean ascending = request.sortDirection() == SortDirection.ASCENDING;

        BooleanExpression filter = review.content.deletedAt.isNull();

        if (request.contentId() != null) {
            filter = filter.and(review.content.id.eq(request.contentId()));
        }

        List<Review> fetched = queryFactory
            .selectFrom(review)
            .where(filter, cursorCondition(request, ascending))
            .orderBy(
                primaryOrder(request.sortBy(), ascending),
                ascending ? review.id.asc() : review.id.desc()
            )
            .limit((long) request.limit() + 1)
            .fetch();

        Long totalCount = queryFactory
            .select(review.count())
            .from(review)
            .where(filter)
            .fetchOne();

        return CursorSlice.from(
            fetched,
            request.limit(),
            totalCount != null ? totalCount : 0L,
            item -> "rating".equals(request.sortBy())
                ? item.getRating().toPlainString()
                : item.getCreatedAt().toString(),
            Review::getId
        );
    }

    private OrderSpecifier<?> primaryOrder(
        String sortBy,
        boolean ascending
    ) {
        return "rating".equals(sortBy)
            ? ascending ? review.rating.asc() : review.rating.desc()
            : ascending ? review.createdAt.asc() : review.createdAt.desc();
    }

    private BooleanExpression cursorCondition(
        ReviewSearchRequest request,
        boolean ascending
    ) {
        if (request.cursor() == null && request.idAfter() == null) {
            return null;
        }

        if (request.cursor() == null || request.idAfter() == null) {
            throw new MoplException(ErrorCode.INVALID_INPUT_VALUE);
        }

        BooleanExpression idCondition = ascending
            ? review.id.gt(request.idAfter())
            : review.id.lt(request.idAfter());

        try {
            if ("rating".equals(request.sortBy())) {
                BigDecimal cursor = new BigDecimal(request.cursor());

                BooleanExpression condition = ascending
                    ? review.rating.gt(cursor)
                    : review.rating.lt(cursor);

                return condition.or(
                    review.rating.eq(cursor).and(idCondition)
                );
            }

            Instant cursor = Instant.parse(request.cursor());

            BooleanExpression condition = ascending
                ? review.createdAt.gt(cursor)
                : review.createdAt.lt(cursor);

            return condition.or(
                review.createdAt.eq(cursor).and(idCondition)
            );

        } catch (DateTimeParseException | NumberFormatException ex) {
            throw new MoplException(ErrorCode.INVALID_INPUT_VALUE);
        }
    }

    private void validate(ReviewSearchRequest request) {
        if (request.limit() == null
            || request.limit() < 1
            || request.limit() > 100
            || request.sortDirection() == null
            || (!"rating".equals(request.sortBy())
                && !"createdAt".equals(request.sortBy()))) {

            throw new MoplException(ErrorCode.INVALID_INPUT_VALUE);
        }
    }
}
