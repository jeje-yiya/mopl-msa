package jejeyiya.mopl.realtime.domain.follow.dto;

import java.util.UUID;
import jejeyiya.mopl.realtime.domain.follow.entity.Follow;

public record FollowDto(UUID id, UUID followeeId, UUID followerId) {

    /**
     * 저장된 팔로우 관계의 ID와 양쪽 사용자 ID를 응답으로 변환합니다.
     */
    public static FollowDto from(Follow follow) {
        return new FollowDto(follow.getId(), follow.getFolloweeId(), follow.getFollowerId());
    }
}
