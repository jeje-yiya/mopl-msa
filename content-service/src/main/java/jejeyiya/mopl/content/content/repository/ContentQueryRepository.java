package jejeyiya.mopl.content.content.repository;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jejeyiya.mopl.content.content.dto.SortDirection;
import jejeyiya.mopl.content.content.dto.request.ContentSearchRequest;
import jejeyiya.mopl.content.content.entity.Content;
import jejeyiya.mopl.content.content.entity.ContentType;
import jejeyiya.mopl.content.content.entity.QContent;
import jejeyiya.mopl.content.global.exception.ErrorCode;
import jejeyiya.mopl.content.global.exception.MoplException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContentQueryRepository {

    private final JPAQueryFactory queryFactory;
    private final QContent content = QContent.content;

    public CursorSlice<Content> search(ContentSearchRequest request) {
        validate(request);

        boolean ascending =
            request.sortDirection() == SortDirection.ASCENDING;

        BooleanExpression filter = buildFilter(request);

        List<Content> fetched = queryFactory
            .selectFrom(content)
            .where(filter, cursorCondition(request, ascending))
            .orderBy(
                primaryOrder(request.sortBy(), ascending),
                ascending ? content.id.asc() : content.id.desc()
            )
            .limit((long) request.limit() + 1)
            .fetch();

        Long totalCount = queryFactory
            .select(content.count())
            .from(content)
            .where(filter)
            .fetchOne();

        CursorSlice<Content> result = CursorSlice.from(
            fetched,
            request.limit(),
            totalCount != null ? totalCount : 0L,
            item -> "rate".equals(request.sortBy())
                ? item.getAverageRating().toPlainString()
                : item.getCreatedAt().toString(),
            Content::getId
        );

        fetchTags(result.data());

        return result;
    }

    private BooleanExpression buildFilter(ContentSearchRequest request) {
        BooleanExpression filter = content.deletedAt.isNull();

        if (request.typeEqual() != null) {
            try {
                filter = filter.and(
                    content.type.eq(
                        ContentType.fromValue(request.typeEqual())
                    )
                );
            } catch (IllegalArgumentException ex) {
                throw new MoplException(ErrorCode.INVALID_INPUT_VALUE);
            }
        }

        if (request.keywordLike() != null
            && !request.keywordLike().isBlank()) {

            String keyword = request.keywordLike().strip();

            filter = filter.and(
                content.title.containsIgnoreCase(keyword)
                    .or(content.description.containsIgnoreCase(keyword))
            );
        }

        if (request.tagsIn() != null && !request.tagsIn().isEmpty()) {
            BooleanBuilder tagsFilter = new BooleanBuilder();

            for (String tag : request.tagsIn()) {
                if (tag != null && !tag.isBlank()) {
                    tagsFilter.or(content.tags.contains(tag));
                }
            }

            if (tagsFilter.hasValue()) {
                filter = filter.and(tagsFilter);
            }
        }

        return filter;
    }

    private OrderSpecifier<?> primaryOrder(
        String sortBy,
        boolean ascending
    ) {
        return "rate".equals(sortBy)
            ? ascending
                ? content.averageRating.asc()
                : content.averageRating.desc()
            : ascending
                ? content.createdAt.asc()
                : content.createdAt.desc();
    }

    private BooleanExpression cursorCondition(
        ContentSearchRequest request,
        boolean ascending
    ) {
        if (request.cursor() == null && request.idAfter() == null) {
            return null;
        }

        if (request.cursor() == null || request.idAfter() == null) {
            throw new MoplException(ErrorCode.INVALID_INPUT_VALUE);
        }

        BooleanExpression idCondition = ascending
            ? content.id.gt(request.idAfter())
            : content.id.lt(request.idAfter());

        try {
            if ("rate".equals(request.sortBy())) {
                BigDecimal cursor = new BigDecimal(request.cursor());

                BooleanExpression condition = ascending
                    ? content.averageRating.gt(cursor)
                    : content.averageRating.lt(cursor);

                return condition.or(
                    content.averageRating.eq(cursor).and(idCondition)
                );
            }

            Instant cursor = Instant.parse(request.cursor());

            BooleanExpression condition = ascending
                ? content.createdAt.gt(cursor)
                : content.createdAt.lt(cursor);

            return condition.or(
                content.createdAt.eq(cursor).and(idCondition)
            );

        } catch (DateTimeParseException | NumberFormatException ex) {
            throw new MoplException(ErrorCode.INVALID_INPUT_VALUE);
        }
    }

    private void fetchTags(List<Content> contents) {
        if (contents.isEmpty()) {
            return;
        }

        List<UUID> ids = contents.stream()
            .map(Content::getId)
            .toList();

        queryFactory
            .selectFrom(content)
            .distinct()
            .leftJoin(content.tags)
            .fetchJoin()
            .where(content.id.in(ids))
            .fetch();
    }

    private void validate(ContentSearchRequest request) {
        if (request.limit() == null
            || request.limit() < 1
            || request.limit() > 100
            || request.sortDirection() == null
            || (!"rate".equals(request.sortBy())
                && !"createdAt".equals(request.sortBy()))) {

            throw new MoplException(ErrorCode.INVALID_INPUT_VALUE);
        }
    }
}
