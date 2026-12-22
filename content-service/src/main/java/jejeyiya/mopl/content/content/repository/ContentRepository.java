package jejeyiya.mopl.content.content.repository;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import jejeyiya.mopl.content.content.entity.Content;
import jejeyiya.mopl.content.content.entity.ContentSource;
import jejeyiya.mopl.content.content.entity.ContentType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContentRepository extends JpaRepository<Content, UUID> {

    Optional<Content> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Content> findBySourceAndTypeAndExternalId(
        ContentSource source,
        ContentType type,
        String externalId
    );

    boolean existsBySourceAndTypeAndExternalId(
        ContentSource source,
        ContentType type,
        String externalId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Content> findForUpdateByIdAndDeletedAtIsNull(UUID id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
    UPDATE Content c
    SET c.ratingSum = c.ratingSum + :ratingDelta,
        c.reviewCount = c.reviewCount + :countDelta,
        c.updatedAt = :now
    WHERE c.id = :contentId
      AND c.deletedAt IS NULL
    """)
    int adjustRatingStatistics(
        @Param("contentId") UUID contentId,
        @Param("ratingDelta") BigDecimal ratingDelta,
        @Param("countDelta") long countDelta,
        @Param("now") Instant now
    );
}