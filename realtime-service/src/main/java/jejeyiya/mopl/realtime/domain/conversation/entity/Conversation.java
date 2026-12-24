package jejeyiya.mopl.realtime.domain.conversation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import jejeyiya.mopl.realtime.global.entity.CreateEntity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "conversations", uniqueConstraints = @UniqueConstraint(
        name = "uk_conversations_pair", columnNames = {"first_user_id", "second_user_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Conversation extends CreateEntity {

    @Column(name = "first_user_id", nullable = false, updatable = false, columnDefinition = "BINARY(16)")
    private UUID firstUserId;

    @Column(name = "second_user_id", nullable = false, updatable = false, columnDefinition = "BINARY(16)")
    private UUID secondUserId;

    public Conversation(UUID firstUserId, UUID secondUserId) {
        this.firstUserId = firstUserId;
        this.secondUserId = secondUserId;
    }
}
