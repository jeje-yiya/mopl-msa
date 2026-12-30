package jejeyiya.mopl.realtime.domain.follow.exception;

import lombok.Getter;

@Getter
public class FollowRegistrationException extends RuntimeException {

    private final String code;

    private FollowRegistrationException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public static FollowRegistrationException selfFollow() {
        return new FollowRegistrationException("SELF_FOLLOW", "자기 자신을 팔로우할 수 없습니다.", null);
    }

    public static FollowRegistrationException duplicate(Throwable cause) {
        return new FollowRegistrationException("DUPLICATE_FOLLOW", "이미 팔로우한 사용자입니다.", cause);
    }

    public static FollowRegistrationException followeeNotFound() {
        return new FollowRegistrationException("FOLLOWEE_NOT_FOUND", "팔로우할 사용자가 존재하지 않습니다.", null);
    }
}
