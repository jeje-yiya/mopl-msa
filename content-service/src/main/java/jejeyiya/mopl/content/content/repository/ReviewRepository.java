package jejeyiya.mopl.content.content.repository;

import jakarta.persistence.LockModeType;
import jejeyiya.mopl.content.content.entity.Review;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, UUID> {

    Optional<Review> findByIdAndContentDeletedAtIsNull(UUID id);

    boolean existsByContentIdAndAuthorId(
        UUID contentId,
        UUID authorId
    );

    @Query("""
    SELECT r.content.id
    FROM Review r
    WHERE r.id = :reviewId
    """)
    Optional<UUID> findContentIdById(
        @Param("reviewId") UUID reviewId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Review> findForUpdateByIdAndContentId(
        UUID id,
        UUID contentId
    );
}