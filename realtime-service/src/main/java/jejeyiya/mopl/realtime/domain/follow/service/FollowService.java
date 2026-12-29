package jejeyiya.mopl.realtime.domain.follow.service;

import java.util.UUID;
import jejeyiya.mopl.realtime.domain.follow.dto.FollowDto;
import jejeyiya.mopl.realtime.domain.follow.entity.Follow;
import jejeyiya.mopl.realtime.domain.follow.exception.FollowRegistrationException;
import jejeyiya.mopl.realtime.domain.follow.repository.FollowRepository;
import jejeyiya.mopl.realtime.global.client.UserServiceClient;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FollowService {

    private final FollowRepository followRepository;
    private final UserServiceClient userServiceClient;

    /**
     * 자기 팔로우와 대상 계정의 존재 여부를 확인한 후 유니크 인덱스가 적용된 관계를 저장합니다.
     */
    public FollowDto register(UUID followerId, UUID followeeId, String accessToken) {
        if (followerId.equals(followeeId)) {
            throw FollowRegistrationException.selfFollow();
        }
        if (!userServiceClient.exists(followeeId, accessToken)) {
            throw FollowRegistrationException.followeeNotFound();
        }

        try {
            return FollowDto.from(followRepository.saveAndFlush(Follow.create(followerId, followeeId)));
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && isFollowPairIndex(violation.getConstraintName())) {
                throw FollowRegistrationException.duplicate(exception);
            }
            throw exception;
        }
    }

    /**
     * H2의 내부 인덱스 표기와 MySQL의 테이블 이름 접두사를 제거해 인덱스 이름을 비교합니다.
     */
    private boolean isFollowPairIndex(String constraintName) {
        if (constraintName == null) {
            return false;
        }
        int backingIndex = constraintName.indexOf(" INDEX ");
        String indexName = backingIndex < 0 ? constraintName : constraintName.substring(0, backingIndex);
        String unqualifiedName = indexName.substring(indexName.lastIndexOf('.') + 1);
        return Follow.PAIR_INDEX.equalsIgnoreCase(unqualifiedName);
    }
}
