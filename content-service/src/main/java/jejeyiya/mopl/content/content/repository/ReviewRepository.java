package jejeyiya.mopl.content.content.repository;

import jejeyiya.mopl.content.content.entity.Review;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<Review, UUID> {

    Optional<Review> findByIdAndContentDeletedAtIsNull(UUID id);

    boolean existsByContentIdAndAuthorId(
        UUID contentId,
        UUID authorId
    );
}