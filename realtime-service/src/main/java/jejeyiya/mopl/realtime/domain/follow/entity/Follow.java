package jejeyiya.mopl.realtime.domain.follow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jejeyiya.mopl.realtime.global.entity.CreateEntity;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Getter
@Table(name = "follows")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Follow extends CreateEntity {

    @Column(columnDefinition = "BINARY(16)")
    private UUID followerId;

    @Column(columnDefinition = "BINARY(16)")
    private UUID followeeId;

    @Builder
    private Follow(UUID followerId, UUID followeeId) {
        this.followerId = followerId;
        this.followeeId = followeeId;
    }

    public static Follow create(UUID followerId, UUID followeeId) {
        return Follow.builder()
                .followerId(followerId)
                .followeeId(followeeId)
                .build();
    }
}
