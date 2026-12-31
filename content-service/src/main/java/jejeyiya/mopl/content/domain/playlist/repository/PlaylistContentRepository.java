package jejeyiya.mopl.content.domain.playlist.repository;

import jejeyiya.mopl.content.domain.playlist.entity.PlaylistContent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PlaylistContentRepository extends JpaRepository<PlaylistContent, UUID> {
}
