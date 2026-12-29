package jejeyiya.mopl.realtime.domain.follow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jejeyiya.mopl.realtime.global.entity.CreateEntity;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.UUID;

@Entity
@Getter
@Table(name = "follows", indexes = @Index(name = Follow.PAIR_INDEX,
        columnList = "follower_id, followee_id", unique = true))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Follow extends CreateEntity {

    public static final String PAIR_INDEX = "uk_follows_follower_followee";

    @Column(nullable = false, columnDefinition = "BINARY(16)")
    private UUID followerId;

    @Column(nullable = false, columnDefinition = "BINARY(16)")
    private UUID followeeId;

    @Builder
    private Follow(UUID followerId, UUID followeeId) {
        this.followerId = Objects.requireNonNull(followerId, "팔로워 ID는 필수입니다.");
        this.followeeId = Objects.requireNonNull(followeeId, "팔로우 대상 ID는 필수입니다.");
    }

    /** 팔로워와 팔로우 대상의 사용자 ID를 확인한 뒤 팔로우 관계를 생성합니다. */
    public static Follow create(UUID followerId, UUID followeeId) {
        return Follow.builder()
                .followerId(followerId)
                .followeeId(followeeId)
                .build();
    }
}
