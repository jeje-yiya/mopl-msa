package jejeyiya.mopl.content.content.repository;

import jakarta.persistence.LockModeType;
import jejeyiya.mopl.content.content.entity.Content;
import jejeyiya.mopl.content.content.entity.ContentSource;
import jejeyiya.mopl.content.content.entity.ContentType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface ContentRepository extends JpaRepository<Content, UUID> {

    Optional<Content> findByIdAndDeletedAtIsNull(UUID id);

    boolean existsBySourceAndTypeAndExternalId(
        ContentSource source,
        ContentType type,
        String externalId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Content> findForUpdateByIdAndDeletedAtIsNull(UUID id);
}