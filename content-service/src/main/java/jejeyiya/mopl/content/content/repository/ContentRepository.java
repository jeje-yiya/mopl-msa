package jejeyiya.mopl.content.content.repository;

import jejeyiya.mopl.content.content.entity.Content;
import jejeyiya.mopl.content.content.entity.ContentSource;
import jejeyiya.mopl.content.content.entity.ContentType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentRepository extends JpaRepository<Content, UUID> {

    Optional<Content> findByIdAndDeletedAtIsNull(UUID id);

    boolean existsBySourceAndTypeAndExternalId(
        ContentSource source,
        ContentType type,
        String externalId
    );
}