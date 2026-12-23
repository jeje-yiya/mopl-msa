package jejeyiya.mopl.realtime.domain.conversation.repository;

import java.util.UUID;
import jejeyiya.mopl.realtime.domain.conversation.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    boolean existsByFirstUserIdAndSecondUserId(UUID firstUserId, UUID secondUserId);
}
