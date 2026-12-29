package jejeyiya.mopl.realtime.domain.follow.repository;

import java.util.UUID;
import jejeyiya.mopl.realtime.domain.follow.entity.Follow;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FollowRepository extends JpaRepository<Follow, UUID> {
}
